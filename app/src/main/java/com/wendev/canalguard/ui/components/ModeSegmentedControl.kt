package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

enum class DetectionMode { Damage, Waste }

/**
 * Two-segment mode selector: 44dp visual height inside a 48dp touch target.
 * Exposed to accessibility as a radio group.
 */
@Composable
fun CanalGuardModeSegmentedControl(
    selected: DetectionMode,
    onSelect: (DetectionMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.control)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .selectableGroup(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .background(colors.paper)
                .border(1.dp, colors.line, shape),
        ) {
            DetectionMode.entries.forEach { mode ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (selected == mode) colors.waterInk else Color.Transparent,
                        ),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            DetectionMode.entries.forEach { mode ->
                val isSelected = selected == mode
                val labelRes = when (mode) {
                    DetectionMode.Damage -> R.string.mode_damage
                    DetectionMode.Waste -> R.string.mode_waste
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = CanalGuardTextStyles.body,
                        color = if (isSelected) colors.surface else colors.ink,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
