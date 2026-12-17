package com.wendev.canalguard.features.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.DangerTriangle
import io.github.wolfeleo2.solaricons.linear.TrashBinTrash
import io.github.wolfeleo2.solaricons.linear.Wrench

/**
 * Visual encoding for an assessment category: a 32dp rounded-12dp tinted icon
 * tile followed by a text label. The encoding is icon + label + tone, never
 * colour alone. TalkBack announces the category name.
 */
@Composable
fun DetectionCategoryBadge(
    category: DetectionCategory,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val glyph: SolarIcon
    val label: String
    val tone: Color
    val tint: Color
    when (category) {
        DetectionCategory.Damage -> {
            glyph = SolarIcons.Linear.DangerTriangle
            label = "Damage"
            tone = colors.severe
            tint = colors.severeTint
        }
        DetectionCategory.Waste -> {
            glyph = SolarIcons.Linear.TrashBinTrash
            label = "Waste"
            tone = colors.moderate
            tint = colors.moderateTint
        }
        DetectionCategory.Metal -> {
            glyph = SolarIcons.Linear.Wrench
            label = "Metal"
            tone = colors.minor
            tint = colors.minorTint
        }
    }
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$label category" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(CanalGuardRadii.control))
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            SolarIcon(
                icon = glyph,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                primaryColor = tone,
            )
        }
        CanalGuardMetaText(
            text = label,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Preview(name = "Detection category badges", showBackground = true, widthDp = 360, heightDp = 96)
@Composable
private fun DetectionCategoryBadgesPreview() {
    PreviewSurface {
        Row(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DetectionCategory.entries.forEach { category ->
                DetectionCategoryBadge(category = category)
            }
        }
    }
}
