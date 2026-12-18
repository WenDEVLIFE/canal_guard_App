package com.wendev.canalguard.assessment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CoverageCalculatorTest {

    private val imageWidth = 800
    private val imageHeight = 600
    private val delta = 1e-9

    private fun detection(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        classId: Int = 0,
        className: String = "crack",
        confidence: Double = 0.80,
    ): CoverageDetection = CoverageDetection(
        classId = classId,
        className = className,
        confidence = confidence,
        boundingBox = CoverageBox(x1 = x1, y1 = y1, x2 = x2, y2 = y2),
    )

    private fun classCoverage(result: CoverageResult, className: String): ClassCoverage {
        for (entry in result.perClass.values) {
            if (entry.className == className) return entry
        }
        fail("No per-class entry named '$className' in ${result.perClass.keys}")
        throw AssertionError("unreachable")
    }

    private fun expectIllegalArgument(expectedMessage: String, block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException with message: $expectedMessage")
        } catch (error: IllegalArgumentException) {
            assertEquals(expectedMessage, error.message)
        }
    }

    @Test
    fun singleBox_countsItsExactArea() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(detection(100.0, 100.0, 300.0, 400.0)),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )

        // 200 wide x 300 tall.
        val expectedPixels = 60000
        val entry = classCoverage(result, "crack")

        assertEquals(expectedPixels, entry.coveragePixels)
        assertEquals(expectedPixels.toDouble() / (800 * 600), entry.coverageRatio, delta)
        assertEquals(entry.coverageRatio * 100.0, entry.coveragePercentage, delta)
        assertEquals(0, entry.classId)
        assertEquals(1, entry.boxCount)
        assertEquals(expectedPixels, result.totalCoveragePixels)
        assertEquals(expectedPixels.toDouble() / (800 * 600), result.totalCoverageRatio, delta)
        assertEquals(imageWidth, result.imageWidth)
        assertEquals(imageHeight, result.imageHeight)
    }

    @Test
    fun heavilyOverlappingBoxes_countTheirUnionOnce() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(100.0, 100.0, 200.0, 200.0),
                detection(150.0, 150.0, 250.0, 250.0),
            ),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )

        // Each box is 100x100. Intersection is 50x50: 10000 + 10000 - 2500 = 17500.
        val expectedUnion = 17500
        val statedSum = 10000 + 10000
        val entry = classCoverage(result, "crack")

        assertEquals(expectedUnion, entry.coveragePixels)
        assertTrue(entry.coveragePixels < statedSum)
        assertEquals(2, entry.boxCount)
        assertEquals(expectedUnion, result.totalCoveragePixels)
    }

    @Test
    fun disjointSameClassBoxes_addUp() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(10.0, 10.0, 20.0, 20.0),
                detection(50.0, 50.0, 60.0, 60.0),
            ),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )

        assertEquals(200, classCoverage(result, "crack").coveragePixels)
        assertEquals(200, result.totalCoveragePixels)
    }

    @Test
    fun boxPastRightAndBottomEdges_isClipped() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(detection(80.0, 80.0, 150.0, 150.0)),
            imageWidth = 100,
            imageHeight = 100,
        )

        // Only the 20x20 region inside the 100x100 frame counts.
        assertEquals(400, classCoverage(result, "crack").coveragePixels)
        assertEquals(400, result.totalCoveragePixels)
    }

    @Test
    fun boxEntirelyOutsideFrame_isSkipped() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(detection(200.0, 200.0, 300.0, 300.0)),
            imageWidth = 100,
            imageHeight = 100,
        )

        assertTrue(result.perClass.isEmpty())
        assertEquals(0, result.totalCoveragePixels)
        assertEquals(0.0, result.totalCoverageRatio, delta)
        assertEquals(0.0, result.totalCoveragePercentage, delta)
    }

    @Test
    fun negativeCoordinates_areClippedWithoutRaising() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(detection(-20.0, -20.0, 30.0, 30.0)),
            imageWidth = 100,
            imageHeight = 100,
        )

        // Clipped to (0, 0) - (30, 30).
        assertEquals(900, classCoverage(result, "crack").coveragePixels)
    }

    @Test
    fun disjointClasses_getIndependentRatios() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(0.0, 0.0, 10.0, 20.0, classId = 0, className = "crack"),
                detection(50.0, 50.0, 60.0, 60.0, classId = 1, className = "spalling"),
            ),
            imageWidth = 100,
            imageHeight = 100,
        )

        val crack = classCoverage(result, "crack")
        val spalling = classCoverage(result, "spalling")

        // 10x20 = 200 pixels, 10x10 = 100 pixels, on a 10000 pixel frame.
        assertEquals(200, crack.coveragePixels)
        assertEquals(100, spalling.coveragePixels)
        assertEquals(0.02, crack.coverageRatio, delta)
        assertEquals(0.01, spalling.coverageRatio, delta)
        assertEquals(300, result.totalCoveragePixels)
        assertEquals(crack.coveragePixels + spalling.coveragePixels, result.totalCoveragePixels)
    }

    @Test
    fun overlappingClasses_partitionPixelsAndHigherIdWins() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(0.0, 0.0, 20.0, 20.0, classId = 0, className = "crack"),
                detection(10.0, 10.0, 30.0, 30.0, classId = 1, className = "spalling"),
            ),
            imageWidth = 100,
            imageHeight = 100,
        )

        val crack = classCoverage(result, "crack")
        val spalling = classCoverage(result, "spalling")

        // Crack owns its 400 pixels minus the 10x10 shared corner.
        assertEquals(300, crack.coveragePixels)
        // Spalling has the higher class_id, so it keeps all 400 of its pixels.
        assertEquals(400, spalling.coveragePixels)
        assertEquals(
            result.perClass.values.sumOf { it.coveragePixels },
            result.totalCoveragePixels,
        )
        assertEquals(700, result.totalCoveragePixels)
    }

    @Test
    fun percentageMatchesRatio() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(detection(0.0, 0.0, 40.0, 50.0)),
            imageWidth = 100,
            imageHeight = 100,
        )

        val entry = classCoverage(result, "crack")
        assertEquals(entry.coverageRatio * 100.0, entry.coveragePercentage, delta)
        assertEquals(result.totalCoverageRatio * 100.0, result.totalCoveragePercentage, delta)
        assertEquals(0.2, result.totalCoverageRatio, delta)
        assertEquals(20.0, result.totalCoveragePercentage, delta)
    }

    @Test
    fun emptyDetections_returnZeroCoverage() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = emptyList(),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )

        assertEquals(imageWidth, result.imageWidth)
        assertEquals(imageHeight, result.imageHeight)
        assertEquals(0, result.totalCoveragePixels)
        assertEquals(0.0, result.totalCoverageRatio, delta)
        assertEquals(0.0, result.totalCoveragePercentage, delta)
        assertTrue(result.perClass.isEmpty())
    }

    @Test
    fun nonPositiveDimensions_raise() {
        expectIllegalArgument("image_width must be a positive integer.") {
            CoverageCalculator.calculateDamageCoverage(emptyList(), 0, 100)
        }
        expectIllegalArgument("image_height must be a positive integer.") {
            CoverageCalculator.calculateDamageCoverage(emptyList(), 100, -5)
        }
        expectIllegalArgument("image_width must be a positive integer.") {
            CoverageCalculator.calculateDamageCoverage(emptyList(), -1, 100)
        }
        expectIllegalArgument("image_height must be a positive integer.") {
            CoverageCalculator.calculateDamageCoverage(emptyList(), 100, 0)
        }
    }

    @Test
    fun degenerateAndMalformedDetections_areSkipped() {
        val detections = listOf(
            detection(10.0, 10.0, 10.0, 20.0),
            detection(10.0, 10.0, 20.0, 10.0),
            detection(Double.NaN, 10.0, 20.0, 20.0),
            detection(0.0, 0.0, Double.POSITIVE_INFINITY, 10.0),
            detection(0.0, 0.0, 10.0, 10.0, confidence = Double.NaN),
            detection(0.0, 0.0, 10.0, 10.0, confidence = Double.NEGATIVE_INFINITY),
            detection(0.0, 0.0, 10.0, 10.0),
        )

        val result = CoverageCalculator.calculateDamageCoverage(
            detections = detections,
            imageWidth = 100,
            imageHeight = 100,
        )

        val entry = classCoverage(result, "crack")
        assertEquals(1, entry.boxCount)
        assertEquals(100, entry.coveragePixels)
        assertEquals(100, result.totalCoveragePixels)
    }

    @Test
    fun perClassKeys_followAscendingClassId() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(0.0, 0.0, 5.0, 5.0, classId = 3, className = "holes"),
                detection(10.0, 0.0, 15.0, 5.0, classId = 1, className = "crack"),
                detection(20.0, 0.0, 25.0, 5.0, classId = 2, className = "spalling"),
            ),
            imageWidth = 100,
            imageHeight = 100,
        )

        assertEquals(listOf(1, 2, 3), result.perClass.keys.toList())
        assertEquals(
            listOf("crack", "spalling", "holes"),
            result.perClass.values.map { it.className },
        )
    }

    @Test
    fun confidenceSummary_usesAcceptedBoxesOnly() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(0.0, 0.0, 10.0, 10.0, confidence = 0.60),
                detection(20.0, 0.0, 30.0, 10.0, confidence = 0.90),
                detection(0.0, 0.0, 0.0, 0.0, confidence = 0.20),
            ),
            imageWidth = 100,
            imageHeight = 100,
        )

        val entry = classCoverage(result, "crack")
        assertEquals(2, entry.boxCount)
        assertEquals(0.90, entry.maxConfidence, delta)
        assertEquals(0.75, entry.meanConfidence, delta)
    }

    @Test
    fun className_usesFirstDetectionForThatClassId() {
        val result = CoverageCalculator.calculateDamageCoverage(
            detections = listOf(
                detection(0.0, 0.0, 10.0, 10.0, classId = 0, className = "crack"),
                detection(20.0, 0.0, 30.0, 10.0, classId = 0, className = "other_name"),
            ),
            imageWidth = 100,
            imageHeight = 100,
        )

        val entry = classCoverage(result, "crack")
        assertNotNull(entry)
        assertEquals("crack", entry.className)
        assertEquals(2, entry.boxCount)
    }
}
