package com.wendev.canalguard.features.result

import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionOverlayMapperTest {

    private val sourceWidth = 128
    private val sourceHeight = 72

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

    private fun overlays(
        detections: List<Detection>,
        model: InferenceModel = InferenceModel.Damage,
        width: Int = sourceWidth,
        height: Int = sourceHeight,
    ) = DetectionOverlayMapper.toOverlays(
        detections = detections,
        model = model,
        sourceWidth = width,
        sourceHeight = height,
    )

    @Test
    fun damageDetection_mapsToNormalizedOverlay() {
        val result = overlays(listOf(detection()))

        assertEquals(1, result.size)
        val box = result.single()
        assertEquals(54f / 128f, box.left, 1e-6f)
        assertEquals(28f / 72f, box.top, 1e-6f)
        assertEquals(74f / 128f, box.right, 1e-6f)
        assertEquals(44f / 72f, box.bottom, 1e-6f)
    }

    @Test
    fun wasteClassZero_isAllowed() {
        val result = overlays(
            detections = listOf(detection(classId = 0)),
            model = InferenceModel.Waste,
        )

        assertEquals(1, result.size)
        val box = result.single()
        assertEquals(54f / 128f, box.left, 1e-6f)
        assertEquals(28f / 72f, box.top, 1e-6f)
        assertEquals(74f / 128f, box.right, 1e-6f)
        assertEquals(44f / 72f, box.bottom, 1e-6f)
    }

    @Test
    fun blockedClasses_areExcludedFromMixedDetections() {
        val allowed = detection(cx = 32f, cy = 24f, width = 20f, height = 16f, classId = 0)
        val blockedDamage = detection(cx = 64f, cy = 36f, width = 120f, height = 70f, classId = 2)
        val damageOverlays = overlays(listOf(allowed, blockedDamage), model = InferenceModel.Damage)

        assertEquals(1, damageOverlays.size)
        assertEquals(22f / 128f, damageOverlays.single().left, 1e-6f)
        assertEquals(16f / 72f, damageOverlays.single().top, 1e-6f)
        assertEquals(42f / 128f, damageOverlays.single().right, 1e-6f)
        assertEquals(32f / 72f, damageOverlays.single().bottom, 1e-6f)

        val wasteAllowed = detection(cx = 32f, cy = 24f, width = 20f, height = 16f, classId = 0)
        val blockedWaste = detection(cx = 64f, cy = 36f, width = 120f, height = 70f, classId = 1)
        val wasteOverlays = overlays(listOf(wasteAllowed, blockedWaste), model = InferenceModel.Waste)

        assertEquals(1, wasteOverlays.size)
        assertEquals(22f / 128f, wasteOverlays.single().left, 1e-6f)
    }

    @Test
    fun allBlocked_returnsEmptyWithoutThrowing() {
        val blocked = listOf(
            detection(classId = 2),
            detection(cx = 20f, cy = 20f, width = 10f, height = 10f, classId = 7),
        )

        assertTrue(overlays(blocked, model = InferenceModel.Damage).isEmpty())
        assertTrue(
            overlays(
                listOf(detection(classId = 1)),
                model = InferenceModel.Waste,
            ).isEmpty(),
        )
    }

    @Test
    fun partiallyOutOfBounds_isClampedAndKept() {
        val topLeftOverflow = detection(cx = -4f, cy = -4f, width = 20f, height = 20f)
        val bottomRightOverflow = detection(cx = 124f, cy = 68f, width = 20f, height = 20f)

        val result = overlays(listOf(topLeftOverflow, bottomRightOverflow))

        assertEquals(2, result.size)
        val first = result[0]
        assertEquals(0f, first.left, 0f)
        assertEquals(0f, first.top, 0f)
        assertEquals(6f / 128f, first.right, 1e-6f)
        assertEquals(6f / 72f, first.bottom, 1e-6f)

        val second = result[1]
        assertEquals(114f / 128f, second.left, 1e-6f)
        assertEquals(58f / 72f, second.top, 1e-6f)
        assertEquals(1f, second.right, 0f)
        assertEquals(1f, second.bottom, 0f)
    }

    @Test
    fun fullyOutsideOrDegenerate_isDropped() {
        val detections = listOf(
            detection(cx = 200f, cy = 36f),
            detection(cx = -100f, cy = 36f),
            detection(cx = 64f, cy = -100f),
            detection(cx = 64f, cy = 200f),
            detection(width = 0f),
            detection(height = 0f),
            detection(width = -10f),
            detection(height = -10f),
        )

        assertTrue(overlays(detections).isEmpty())
    }

    @Test
    fun nonFiniteDetections_areDroppedButValidOnesRemain() {
        val detections = listOf(
            detection(cx = Float.NaN),
            detection(cy = Float.POSITIVE_INFINITY),
            detection(width = Float.NaN),
            detection(height = Float.POSITIVE_INFINITY),
            detection(cx = 32f, cy = 24f, width = 20f, height = 16f),
        )

        val result = overlays(detections)

        assertEquals(1, result.size)
        assertEquals(22f / 128f, result.single().left, 1e-6f)
    }

    @Test
    fun invalidSourceDimensions_returnEmpty() {
        val detections = listOf(detection())

        assertTrue(overlays(detections, width = 0).isEmpty())
        assertTrue(overlays(detections, height = 0).isEmpty())
        assertTrue(overlays(detections, width = -128, height = 72).isEmpty())
        assertTrue(overlays(detections, width = 128, height = -72).isEmpty())
    }

    @Test
    fun multipleAllowedDetections_preserveOrderAndAreFinite() {
        val first = detection(cx = 32f, cy = 24f, width = 20f, height = 16f, classId = 0)
        val second = detection(cx = 96f, cy = 48f, width = 20f, height = 16f, classId = 1)

        val result = overlays(listOf(first, second))

        assertEquals(2, result.size)
        assertEquals(22f / 128f, result[0].left, 1e-6f)
        assertEquals(86f / 128f, result[1].left, 1e-6f)
        assertEquals(40f / 72f, result[1].top, 1e-6f)
        assertEquals(106f / 128f, result[1].right, 1e-6f)
        assertEquals(56f / 72f, result[1].bottom, 1e-6f)
        for (box in result) {
            assertTrue(box.left.isFinite() && box.top.isFinite())
            assertTrue(box.right.isFinite() && box.bottom.isFinite())
        }
    }
}
