package com.wendev.canalguard.features.result

import java.util.Locale
import kotlin.math.roundToInt

private const val NOT_RECORDED = "—"

private fun coveragePercentOrNull(coverage: Float?): Float? {
    val value = coverage ?: return null
    if (!value.isFinite() || value < 0f) return null
    return value * 100f
}

/**
 * Formats a 0..1 coverage fraction for display without rounding small nonzero
 * coverage down to `0%`: `<0.1%` below a tenth of a percent, one decimal below
 * 10%, and whole percents from 10% up. Null, non-finite, or negative values
 * render the honest `—` placeholder.
 */
internal fun formatCoveragePercent(coverage: Float?): String {
    val percent = coveragePercentOrNull(coverage) ?: return NOT_RECORDED
    return when {
        percent <= 0f -> "0%"
        percent < 0.1f -> "<0.1%"
        percent < 10f -> String.format(Locale.US, "%.1f%%", percent)
        else -> "${percent.roundToInt()}%"
    }
}

/** Spoken equivalent of [formatCoveragePercent] for TalkBack metric tiles. */
internal fun coverageContentDescription(coverage: Float?): String {
    val percent = coveragePercentOrNull(coverage) ?: return "Coverage, not recorded"
    return when {
        percent <= 0f -> "Coverage, 0 percent"
        percent < 0.1f -> "Coverage, less than 0.1 percent"
        percent < 10f -> String.format(Locale.US, "Coverage, %.1f percent", percent)
        else -> "Coverage, ${percent.roundToInt()} percent"
    }
}
