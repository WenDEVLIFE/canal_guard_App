package com.wendev.canalguard.assessment

/**
 * Coverage-based severity classification ported verbatim from Python `src/assessment/severity.py`.
 *
 * Each band boundary is evaluated on the uncertainty interval
 * `[ratio - COVERAGE_MARGIN, ratio + COVERAGE_MARGIN]` with the lower bound clamped at 0.0.
 * Both bounds must land in the same band; otherwise the result is `"inconclusive"`.
 * Bands are provisional and are not a structural safety certification.
 */
object SeverityClassifier {
    const val MINOR_MAX_RATIO = 0.15
    const val MODERATE_MAX_RATIO = 0.40
    const val COVERAGE_MARGIN = 0.07

    /** Return a coverage ratio as a Double, or throw if it is unusable. */
    fun validateCoverageRatio(coverageRatio: Double): Double {
        if (!coverageRatio.isFinite()) {
            throw IllegalArgumentException(
                "Coverage ratio must be a finite number between 0 and 1."
            )
        }
        if (coverageRatio < 0) {
            throw IllegalArgumentException(
                "Coverage ratio cannot be negative."
            )
        }
        if (coverageRatio > 1.0 + 1e-9) {
            throw IllegalArgumentException(
                "Coverage ratio cannot exceed 1.0."
            )
        }
        return coverageRatio
    }

    /** Return the severity band a single coverage ratio falls in. */
    fun classifyBand(ratio: Double): String {
        if (ratio < MINOR_MAX_RATIO) return "minor"
        if (ratio <= MODERATE_MAX_RATIO) return "moderate"
        return "severe"
    }

    /** Classify a damage coverage ratio into a severity band. */
    fun classifySeverity(coverageRatio: Double): SeverityDetail {
        val ratio = validateCoverageRatio(coverageRatio)

        if (ratio == 0.0) {
            return SeverityDetail(
                severity = null,
                reason = "no_coverage",
                coverageRatio = 0.0,
                lowerBound = 0.0,
                upperBound = COVERAGE_MARGIN,
                margin = COVERAGE_MARGIN,
            )
        }

        val lowerBound = maxOf(0.0, ratio - COVERAGE_MARGIN)
        val upperBound = ratio + COVERAGE_MARGIN
        val lowerBand = classifyBand(lowerBound)
        val upperBand = classifyBand(upperBound)
        val severity = if (lowerBand == upperBand) lowerBand else "inconclusive"

        return SeverityDetail(
            severity = severity,
            reason = null,
            coverageRatio = ratio,
            lowerBound = lowerBound,
            upperBound = upperBound,
            margin = COVERAGE_MARGIN,
        )
    }
}
