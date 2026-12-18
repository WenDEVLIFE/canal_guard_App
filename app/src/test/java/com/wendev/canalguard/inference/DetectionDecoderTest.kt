package com.wendev.canalguard.inference

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionDecoderTest {

    private val anchors = DetectorTensorContract.ANCHORS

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

    private fun assertDetection(
        detection: Detection,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        confidence: Float,
        classId: Int,
    ) {
        assertEquals(cx, detection.cx, 1e-3f)
        assertEquals(cy, detection.cy, 1e-3f)
        assertEquals(width, detection.width, 1e-3f)
        assertEquals(height, detection.height, 1e-3f)
        assertEquals(confidence, detection.confidence, 1e-4f)
        assertEquals(classId, detection.classId)
    }

    @Test
    fun decode_damageSingleAnchor_mapsLetterboxedBoxToPhotoSpace() {
        val output = outputFor(InferenceModel.Damage)
        output.setBox(anchor = 0, cx = 320f, cy = 320f, width = 100f, height = 80f)
        output.setScores(0, 0.9f, 0.1f)

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Damage,
            scale = 0.5f,
            padX = 0f,
            padY = 140f,
            sourceWidth = 1280,
            sourceHeight = 720,
        )

        assertEquals(1, detections.size)
        assertDetection(
            detections.single(),
            cx = 640f,
            cy = 360f,
            width = 200f,
            height = 160f,
            confidence = 0.9f,
            classId = 0,
        )
        assertEquals(540f, detections.single().left, 1e-3f)
        assertEquals(280f, detections.single().top, 1e-3f)
        assertEquals(740f, detections.single().right, 1e-3f)
        assertEquals(440f, detections.single().bottom, 1e-3f)
    }

    @Test
    fun decode_picksHighestClassChannel() {
        val output = outputFor(InferenceModel.Damage)
        output.setBox(anchor = 3, cx = 320f, cy = 320f, width = 100f, height = 80f)
        output.setScores(3, 0.2f, 0.8f)

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Damage,
            scale = 0.5f,
            padX = 0f,
            padY = 140f,
            sourceWidth = 1280,
            sourceHeight = 720,
        )

        assertEquals(1, detections.size)
        assertEquals(1, detections.single().classId)
        assertEquals(0.8f, detections.single().confidence, 1e-4f)
    }

    @Test
    fun decode_excludesScoreEqualToThreshold_andUsesStrictlyGreater() {
        val output = outputFor(InferenceModel.Damage)
        val box = { anchor: Int, cx: Float ->
            output.setBox(anchor, cx = cx, cy = 320f, width = 40f, height = 40f)
        }
        box(0, 320f)
        output.setScores(0, 0.25f, 0.1f)
        box(1, 360f)
        output.setScores(1, 0.2501f, 0.1f)
        box(2, 400f)
        output.setScores(2, 0.2499f, 0.1f)

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Damage,
            scale = 0.5f,
            padX = 0f,
            padY = 140f,
            sourceWidth = 1280,
            sourceHeight = 720,
            confidenceThreshold = 0.25f,
        )

        assertEquals(1, detections.size)
        assertEquals(0.2501f, detections.single().confidence, 1e-6f)
        assertEquals((360f - 0f) / 0.5f, detections.single().cx, 1e-3f)
    }

    @Test
    fun decode_wasteSingleClass_andChannelMajorIndexing() {
        val output = outputFor(InferenceModel.Waste)
        output.setBox(anchor = 0, cx = 100f, cy = 200f, width = 50f, height = 60f)
        output.setScores(0, 0.6f)
        output.setBox(anchor = 2100, cx = 300f, cy = 400f, width = 80f, height = 100f)
        output.setScores(2100, 0.9f)
        // A wide box must not bleed across anchors in another channel.
        output.setBox(anchor = 8399, cx = 500f, cy = 300f, width = 40f, height = 40f)
        output.setScores(8399, 0.1f)

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Waste,
            scale = 1f,
            padX = 0f,
            padY = 0f,
            sourceWidth = 640,
            sourceHeight = 640,
        )

        assertEquals(2, detections.size)
        assertDetection(detections[0], 100f, 200f, 50f, 60f, 0.6f, classId = 0)
        assertDetection(detections[1], 300f, 400f, 80f, 100f, 0.9f, classId = 0)
    }

    @Test
    fun decode_clampsBoxesToSource_andDropsOutsideOrInvalidBoxes() {
        val output = outputFor(InferenceModel.Damage)
        // Partly outside left/top: photo cx=20, cy=0, w=200, h=160 -> clamped to [0,120]x[0,80].
        output.setBox(anchor = 0, cx = 10f, cy = 140f, width = 100f, height = 80f)
        output.setScores(0, 0.9f, 0.1f)
        // Fully outside right: photo left=3900 -> clamped right <= left -> dropped.
        output.setBox(anchor = 1, cx = 2000f, cy = 320f, width = 100f, height = 80f)
        output.setScores(1, 0.9f, 0.1f)
        // Collapsed width.
        output.setBox(anchor = 2, cx = 320f, cy = 320f, width = 0f, height = 80f)
        output.setScores(2, 0.9f, 0.1f)
        // Negative height.
        output.setBox(anchor = 3, cx = 320f, cy = 320f, width = 100f, height = -5f)
        output.setScores(3, 0.9f, 0.1f)
        // Non-finite coordinates.
        output.setBox(anchor = 4, cx = Float.NaN, cy = 320f, width = 100f, height = 80f)
        output.setScores(4, 0.9f, 0.1f)
        output.setBox(anchor = 5, cx = 320f, cy = Float.POSITIVE_INFINITY, width = 100f, height = 80f)
        output.setScores(5, 0.9f, 0.1f)
        output.setBox(anchor = 6, cx = 320f, cy = 320f, width = Float.NaN, height = 80f)
        output.setScores(6, 0.9f, 0.1f)
        output.setBox(anchor = 7, cx = 320f, cy = 320f, width = 100f, height = Float.NEGATIVE_INFINITY)
        output.setScores(7, 0.9f, 0.1f)
        // Non-finite score.
        output.setBox(anchor = 8, cx = 320f, cy = 320f, width = 100f, height = 80f)
        output.setScores(8, Float.NaN, 0.1f)

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Damage,
            scale = 0.5f,
            padX = 0f,
            padY = 140f,
            sourceWidth = 1280,
            sourceHeight = 720,
        )

        assertEquals(1, detections.size)
        assertDetection(detections.single(), 60f, 40f, 120f, 80f, 0.9f, classId = 0)
            .also {
                assertTrue(detections.single().left >= 0f)
                assertTrue(detections.single().top >= 0f)
                assertTrue(detections.single().right <= 1280f)
                assertTrue(detections.single().bottom <= 720f)
            }
    }

    @Test
    fun decode_rejectsInvalidArguments() {
        val damage = outputFor(InferenceModel.Damage)
        val valid = { output: FloatArray, scale: Float, padX: Float, padY: Float, w: Int, h: Int, t: Float ->
            DetectionDecoder.decode(
                output = output,
                model = InferenceModel.Damage,
                scale = scale,
                padX = padX,
                padY = padY,
                sourceWidth = w,
                sourceHeight = h,
                confidenceThreshold = t,
            )
        }

        val invalidCalls = listOf<() -> Unit>(
            { valid(FloatArray(10), 0.5f, 0f, 0f, 640, 640, 0.25f) },
            { valid(damage, 0f, 0f, 0f, 640, 640, 0.25f) },
            { valid(damage, -1f, 0f, 0f, 640, 640, 0.25f) },
            { valid(damage, Float.NaN, 0f, 0f, 640, 640, 0.25f) },
            { valid(damage, Float.POSITIVE_INFINITY, 0f, 0f, 640, 640, 0.25f) },
            { valid(damage, 0.5f, Float.NaN, 0f, 640, 640, 0.25f) },
            { valid(damage, 0.5f, 0f, Float.POSITIVE_INFINITY, 640, 640, 0.25f) },
            { valid(damage, 0.5f, 0f, 0f, 0, 640, 0.25f) },
            { valid(damage, 0.5f, 0f, 0f, 640, 0, 0.25f) },
            { valid(damage, 0.5f, 0f, 0f, 640, 640, -0.1f) },
            { valid(damage, 0.5f, 0f, 0f, 640, 640, 1.1f) },
            { valid(damage, 0.5f, 0f, 0f, 640, 640, Float.NaN) },
        )
        invalidCalls.forEach { call ->
            val thrown = try {
                call()
                null
            } catch (error: Throwable) {
                error
            }
            assertTrue("Expected IllegalArgumentException but was $thrown", thrown is IllegalArgumentException)
        }
    }

    @Test
    fun decode_returnsMultipleDetectionsInAnchorOrder_withoutMutatingOutput() {
        val output = outputFor(InferenceModel.Damage)
        output.setBox(anchor = 10, cx = 200f, cy = 200f, width = 40f, height = 40f)
        output.setScores(10, 0.6f, 0.1f)
        output.setBox(anchor = 2, cx = 100f, cy = 100f, width = 30f, height = 30f)
        output.setScores(2, 0.9f, 0.1f)
        output.setBox(anchor = 900, cx = 400f, cy = 400f, width = 50f, height = 50f)
        output.setScores(900, 0.8f, 0.1f)
        val snapshot = output.copyOf()

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Damage,
            scale = 1f,
            padX = 0f,
            padY = 0f,
            sourceWidth = 640,
            sourceHeight = 640,
        )

        assertEquals(3, detections.size)
        // Returned in anchor order (2, 10, 900), not sorted by confidence.
        assertEquals(listOf(0.9f, 0.6f, 0.8f), detections.map { it.confidence })
        assertEquals(listOf(100f, 200f, 400f), detections.map { it.cx })
        assertArrayEquals(snapshot, output, 0f)
    }

    @Test
    fun decode_preprocessedOverload_usesTransformMetadata() {
        val output = outputFor(InferenceModel.Waste)
        output.setBox(anchor = 0, cx = 320f, cy = 320f, width = 100f, height = 80f)
        output.setScores(0, 0.9f)
        val preprocessed = PreprocessedImage(
            input = FloatArray(DetectorTensorContract.INPUT_ELEMENT_COUNT),
            width = 640,
            height = 640,
            scale = 0.5f,
            padX = 0,
            padY = 140,
            sourceWidth = 1280,
            sourceHeight = 720,
        )

        val detections = DetectionDecoder.decode(
            output = output,
            model = InferenceModel.Waste,
            preprocessed = preprocessed,
        )

        assertEquals(1, detections.size)
        assertDetection(detections.single(), 640f, 360f, 200f, 160f, 0.9f, classId = 0)
    }
}
