package com.wendev.canalguard.features.result

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverageFormatTest {

    @Test
    fun missingOrInvalidCoverage_rendersNotRecorded() {
        val invalid = listOf(
            null,
            Float.NaN,
            Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY,
            -0.01f,
        )
        for (coverage in invalid) {
            assertEquals("—", formatCoveragePercent(coverage))
            assertEquals("Coverage, not recorded", coverageContentDescription(coverage))
        }
    }

    @Test
    fun zeroCoverage_rendersZeroPercent() {
        assertEquals("0%", formatCoveragePercent(0f))
        assertEquals("Coverage, 0 percent", coverageContentDescription(0f))
    }

    @Test
    fun tinyNonzeroCoverage_rendersLessThanPointOnePercent() {
        assertEquals("<0.1%", formatCoveragePercent(0.0005f))
        assertEquals(
            "Coverage, less than 0.1 percent",
            coverageContentDescription(0.0005f),
        )
    }

    @Test
    fun smallCoverage_rendersOneDecimalBelowTenPercent() {
        assertEquals("0.2%", formatCoveragePercent(0.00195f))
        assertEquals("Coverage, 0.2 percent", coverageContentDescription(0.00195f))

        assertEquals("0.4%", formatCoveragePercent(0.004f))
        assertEquals("Coverage, 0.4 percent", coverageContentDescription(0.004f))

        assertEquals("9.0%", formatCoveragePercent(0.09f))
        assertEquals("Coverage, 9.0 percent", coverageContentDescription(0.09f))
    }

    @Test
    fun coverageAtOrAboveTenPercent_roundsToWholePercent() {
        assertEquals("10%", formatCoveragePercent(0.1f))
        assertEquals("Coverage, 10 percent", coverageContentDescription(0.1f))

        assertEquals("12%", formatCoveragePercent(0.124f))
        assertEquals("Coverage, 12 percent", coverageContentDescription(0.124f))

        assertEquals("100%", formatCoveragePercent(1f))
        assertEquals("Coverage, 100 percent", coverageContentDescription(1f))
    }
}
