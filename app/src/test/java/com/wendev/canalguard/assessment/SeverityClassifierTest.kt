package com.wendev.canalguard.assessment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SeverityClassifierTest {

    private val delta = 1e-9

    private fun expectIllegalArgument(expectedMessage: String, block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException with message: $expectedMessage")
        } catch (error: IllegalArgumentException) {
            assertEquals(expectedMessage, error.message)
        }
    }

    @Test
    fun clearlyMinor_isStable() {
        val result = SeverityClassifier.classifySeverity(0.02)

        assertEquals("minor", result.severity)
        assertNull(result.reason)
        // 0.02 - 0.07 dips below zero and is clamped to 0.0.
        assertEquals(0.0, result.lowerBound, delta)
        assertEquals(0.09, result.upperBound, delta)
        assertEquals(0.02, result.coverageRatio, delta)
        assertEquals(0.07, result.margin, delta)
    }

    @Test
    fun clearlyModerate_isStable() {
        val result = SeverityClassifier.classifySeverity(0.28)

        assertEquals("moderate", result.severity)
        assertNull(result.reason)
        assertEquals(0.21, result.lowerBound, delta)
        assertEquals(0.35, result.upperBound, delta)
    }

    @Test
    fun clearlySevere_isStable() {
        val result = SeverityClassifier.classifySeverity(0.60)

        assertEquals("severe", result.severity)
        assertNull(result.reason)
        assertEquals(0.53, result.lowerBound, delta)
        assertEquals(0.67, result.upperBound, delta)
    }

    @Test
    fun minorModerateBoundary_isInconclusive() {
        val result = SeverityClassifier.classifySeverity(0.15)

        // Lower bound is minor, upper bound is moderate.
        assertTrue(result.lowerBound < SeverityClassifier.MINOR_MAX_RATIO)
        assertTrue(result.upperBound > SeverityClassifier.MINOR_MAX_RATIO)
        assertEquals("inconclusive", result.severity)
        assertNull(result.reason)
    }

    @Test
    fun moderateSevereBoundary_isInconclusive() {
        val result = SeverityClassifier.classifySeverity(0.40)

        // Lower bound is moderate, upper bound is severe.
        assertTrue(result.lowerBound <= SeverityClassifier.MODERATE_MAX_RATIO)
        assertTrue(result.upperBound > SeverityClassifier.MODERATE_MAX_RATIO)
        assertEquals("inconclusive", result.severity)
    }

    @Test
    fun zeroRatio_hasNoSeverity() {
        val result = SeverityClassifier.classifySeverity(0.0)

        assertNull(result.severity)
        assertEquals("no_coverage", result.reason)
        assertEquals(0.0, result.lowerBound, delta)
        assertEquals(0.0, result.coverageRatio, delta)
        assertEquals(0.07, result.upperBound, delta)
        assertEquals(0.07, result.margin, delta)
    }

    @Test
    fun fullRatio_isSevere() {
        val result = SeverityClassifier.classifySeverity(1.0)

        assertEquals("severe", result.severity)
        assertEquals(0.93, result.lowerBound, delta)
        // The upper bound may exceed 1.0; it is not clamped.
        assertEquals(1.07, result.upperBound, delta)
    }

    @Test
    fun lowerBound_neverGoesNegative() {
        for (ratio in listOf(0.0, 0.01, 0.05, 0.069, 0.07)) {
            val result = SeverityClassifier.classifySeverity(ratio)
            assertTrue("lower bound was ${result.lowerBound} for $ratio", result.lowerBound >= 0.0)
        }
    }

    @Test
    fun result_reportsInputsAndMargin() {
        val result = SeverityClassifier.classifySeverity(0.28)

        assertEquals(0.28, result.coverageRatio, delta)
        assertEquals(0.07, result.margin, delta)
        assertNull(result.reason)
    }

    @Test
    fun negativeRatio_isRejected() {
        expectIllegalArgument("Coverage ratio cannot be negative.") {
            SeverityClassifier.classifySeverity(-0.01)
        }
    }

    @Test
    fun negativeRatioJustBelowZero_isRejected() {
        expectIllegalArgument("Coverage ratio cannot be negative.") {
            SeverityClassifier.classifySeverity(-1e-12)
        }
    }

    @Test
    fun nonFiniteRatio_isRejected() {
        val message = "Coverage ratio must be a finite number between 0 and 1."
        for (ratio in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            expectIllegalArgument(message) {
                SeverityClassifier.classifySeverity(ratio)
            }
        }
    }

    @Test
    fun ratioAboveOne_isRejected() {
        expectIllegalArgument("Coverage ratio cannot exceed 1.0.") {
            SeverityClassifier.classifySeverity(1.01)
        }
        expectIllegalArgument("Coverage ratio cannot exceed 1.0.") {
            SeverityClassifier.classifySeverity(1.0 + 1e-8)
        }
    }

    @Test
    fun floatRoundoffAboveOne_isAccepted() {
        // 1.0 + 1e-12 is within the documented 1e-9 tolerance.
        val result = SeverityClassifier.classifySeverity(1.0 + 1e-12)

        assertEquals("severe", result.severity)
        assertTrue(result.upperBound.isFinite())
        assertEquals(1.0, result.coverageRatio, 1e-9)
        assertEquals(0.93, result.lowerBound, 1e-9)
        assertEquals(1.07, result.upperBound, 1e-9)
    }

    @Test
    fun classifyBand_boundariesMatchPython() {
        assertEquals("minor", SeverityClassifier.classifyBand(0.0))
        assertEquals("minor", SeverityClassifier.classifyBand(0.1499))
        assertEquals("moderate", SeverityClassifier.classifyBand(0.15))
        assertEquals("moderate", SeverityClassifier.classifyBand(0.40))
        assertEquals("severe", SeverityClassifier.classifyBand(0.4001))
        assertEquals("severe", SeverityClassifier.classifyBand(1.0))
    }

    @Test
    fun validateCoverageRatio_returnsValidRatio() {
        assertEquals(0.3, SeverityClassifier.validateCoverageRatio(0.3), delta)
        assertEquals(1.0, SeverityClassifier.validateCoverageRatio(1.0), delta)
        assertEquals(0.0, SeverityClassifier.validateCoverageRatio(0.0), delta)
    }
}
