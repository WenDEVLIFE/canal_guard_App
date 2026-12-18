package com.wendev.canalguard.inference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NmsTest {

    private fun box(
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        confidence: Float,
        classId: Int = 0,
    ) = Detection(cx, cy, width, height, confidence, classId)

    @Test
    fun intersectionOverUnion_knownCases() {
        val unit = box(cx = 5f, cy = 5f, width = 10f, height = 10f, confidence = 0.9f)

        assertEquals(1f, Nms.intersectionOverUnion(unit, unit.copy()), 1e-6f)

        assertEquals(
            0f,
            Nms.intersectionOverUnion(unit, box(25f, 5f, 10f, 10f, 0.8f)),
            1e-6f,
        )

        // Half overlap: 5x10 intersection, union 100 + 100 - 50 = 150 -> 1/3.
        assertEquals(
            1f / 3f,
            Nms.intersectionOverUnion(unit, box(10f, 5f, 10f, 10f, 0.8f)),
            1e-5f,
        )

        // Touching edges have zero intersection width.
        assertEquals(
            0f,
            Nms.intersectionOverUnion(unit, box(15f, 5f, 10f, 10f, 0.8f)),
            0f,
        )

        // Contained box: intersection 25, union 100 -> 0.25.
        assertEquals(
            0.25f,
            Nms.intersectionOverUnion(unit, box(5f, 5f, 5f, 5f, 0.8f)),
            1e-6f,
        )
    }

    @Test
    fun apply_suppressesLowerConfidenceOverlappingSameClass() {
        val high = box(100f, 100f, 100f, 100f, confidence = 0.9f)
        val overlapping = box(105f, 100f, 100f, 100f, confidence = 0.8f)
        val underThreshold = box(150f, 100f, 100f, 100f, confidence = 0.7f)
        val disjoint = box(400f, 400f, 100f, 100f, confidence = 0.6f)

        val kept = Nms.apply(listOf(underThreshold, overlapping, disjoint, high))

        assertEquals(listOf(high, underThreshold, disjoint), kept)
    }

    @Test
    fun apply_neverSuppressesAcrossClasses() {
        val first = box(100f, 100f, 100f, 100f, confidence = 0.9f, classId = 0)
        val second = box(100f, 100f, 100f, 100f, confidence = 0.8f, classId = 1)

        val kept = Nms.apply(listOf(first, second))

        assertEquals(listOf(first, second), kept)
    }

    @Test
    fun apply_sortsByConfidenceDescending_thenClassIdAscending() {
        val lowClass1 = box(10f, 10f, 10f, 10f, confidence = 0.7f, classId = 1)
        val high = box(100f, 100f, 10f, 10f, confidence = 0.9f, classId = 2)
        val lowClass0 = box(200f, 200f, 10f, 10f, confidence = 0.7f, classId = 0)

        val kept = Nms.apply(listOf(lowClass1, high, lowClass0))

        assertEquals(listOf(high, lowClass0, lowClass1), kept)
    }

    @Test
    fun apply_equalConfidenceSameClassOverlap_keepsFirstInInputOrder() {
        val first = box(100f, 100f, 100f, 100f, confidence = 0.8f, classId = 0)
        val second = box(100f, 100f, 100f, 100f, confidence = 0.8f, classId = 0)

        val kept = Nms.apply(listOf(first, second))

        assertEquals(listOf(first), kept)
    }

    @Test
    fun apply_onlyKeptBoxesSuppressLaterCandidates() {
        // A-B and B-C overlap above 0.7 (shift 10 -> 0.818), but A-C overlap is
        // ~0.667 <= 0.7, so C survives because B was suppressed.
        val a = box(100f, 100f, 100f, 100f, confidence = 0.9f)
        val b = box(110f, 100f, 100f, 100f, confidence = 0.8f)
        val c = box(120f, 100f, 100f, 100f, confidence = 0.7f)

        val kept = Nms.apply(listOf(c, b, a))

        assertEquals(listOf(a, c), kept)
    }

    @Test
    fun apply_suppressesOnlyWhenIouStrictlyGreaterThanThreshold() {
        // Contained 10x5 box inside a 10x10 box has IoU exactly 0.5.
        val outer = box(5f, 5f, 10f, 10f, confidence = 0.9f)
        val half = box(5f, 2.5f, 10f, 5f, confidence = 0.8f)
        val moreThanHalf = box(5f, 3f, 10f, 6f, confidence = 0.7f)

        assertEquals(
            listOf(outer, half),
            Nms.apply(listOf(outer, half, moreThanHalf), iouThreshold = 0.5f),
        )
    }

    @Test
    fun apply_handlesEmptyAndSingleLists() {
        val single = box(10f, 10f, 10f, 10f, confidence = 0.5f)

        assertTrue(Nms.apply(emptyList()).isEmpty())
        assertEquals(listOf(single), Nms.apply(listOf(single)))
    }

    @Test
    fun apply_rejectsInvalidThresholds() {
        val single = box(10f, 10f, 10f, 10f, confidence = 0.5f)

        listOf(-0.01f, 1.01f, Float.NaN).forEach { threshold ->
            val thrown = try {
                Nms.apply(listOf(single), iouThreshold = threshold)
                null
            } catch (error: Throwable) {
                error
            }
            assertTrue(
                "Expected IllegalArgumentException for threshold $threshold but was $thrown",
                thrown is IllegalArgumentException,
            )
        }
    }
}
