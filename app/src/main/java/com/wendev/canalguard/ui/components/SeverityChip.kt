package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.bold.Circle as BoldCircle
import io.github.wolfeleo2.solaricons.bold.DangerTriangle
import io.github.wolfeleo2.solaricons.bold.QuestionCircle
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Circle as LinearCircle

enum class SeverityLevel { Severe, Moderate, Minor, Inconclusive }

/**
 * Severity chip: icon + word + colour, never colour alone.
 * TalkBack announces "Severity, <label>"; the icon is decorative.
 */
@Composable
fun CanalGuardSeverityChip(
    severity: SeverityLevel,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val fill: androidx.compose.ui.graphics.Color
    val accent: androidx.compose.ui.graphics.Color
    val glyph: SolarIcon
    when (severity) {
        SeverityLevel.Severe -> {
            fill = colors.severeTint
            accent = colors.severe
            glyph = SolarIcons.Bold.DangerTriangle
        }
        SeverityLevel.Moderate -> {
            fill = colors.moderateTint
            accent = colors.moderate
            glyph = SolarIcons.Bold.BoldCircle
        }
        SeverityLevel.Minor -> {
            fill = colors.minorTint
            accent = colors.minor
            glyph = SolarIcons.Linear.LinearCircle
        }
        SeverityLevel.Inconclusive -> {
            fill = colors.paper
            accent = colors.inkMuted
            glyph = SolarIcons.Bold.QuestionCircle
        }
    }
    val shape = RoundedCornerShape(CanalGuardRadii.pill)
    val description = stringResource(R.string.severity_semantics, label)
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(fill)
            .border(1.dp, accent, shape)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = CanalGuardSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SolarIcon(
            icon = glyph,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            primaryColor = accent,
        )
        CanalGuardMetaText(
            text = label,
            color = accent,
            maxLines = 1,
            softWrap = false,
        )
    }
}
