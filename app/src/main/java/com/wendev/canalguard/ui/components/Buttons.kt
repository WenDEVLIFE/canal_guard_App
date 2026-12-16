package com.wendev.canalguard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/**
 * Primary action: 56dp minimum height (grows for wrapped labels), full width,
 * ink fill with surface label. While [loading], the label is replaced by a
 * 24dp spinner and the button keeps its 56dp height.
 */
@Composable
fun CanalGuardPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = MaterialTheme.canalGuardColors
    Button(
        onClick = { if (!loading) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(CanalGuardRadii.control),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.ink,
            contentColor = colors.surface,
            disabledContainerColor = colors.inkMuted.copy(alpha = 0.4f),
            disabledContentColor = colors.surface,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = PaddingValues(
            horizontal = CanalGuardSpacing.lg,
            vertical = CanalGuardSpacing.sm,
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = colors.surface,
                strokeWidth = 2.dp,
                strokeCap = StrokeCap.Butt,
                trackColor = Color.Transparent,
            )
        } else {
            Text(
                text = text,
                style = CanalGuardTextStyles.section,
                color = colors.surface,
            )
        }
    }
}

/** Secondary action: 56dp minimum height, full width, 1dp line border, ink label. */
@Composable
fun CanalGuardSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.canalGuardColors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(CanalGuardRadii.control),
        border = BorderStroke(1.dp, if (enabled) colors.line else colors.line.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.ink,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.inkMuted,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = PaddingValues(
            horizontal = CanalGuardSpacing.lg,
            vertical = CanalGuardSpacing.sm,
        ),
    ) {
        Text(
            text = text,
            style = CanalGuardTextStyles.body,
            color = LocalContentColor.current,
        )
    }
}

/** Inline text action; 48dp minimum height, no border, optional underline. */
@Composable
fun CanalGuardTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    underlined: Boolean = false,
    color: Color = MaterialTheme.canalGuardColors.waterInk,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(CanalGuardRadii.control),
        colors = ButtonDefaults.textButtonColors(
            containerColor = Color.Transparent,
            contentColor = color,
            disabledContentColor = color.copy(alpha = 0.38f),
        ),
        contentPadding = PaddingValues(
            horizontal = CanalGuardSpacing.xs,
            vertical = CanalGuardSpacing.xs,
        ),
    ) {
        Text(
            text = text,
            style = CanalGuardTextStyles.body.copy(
                textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
            ),
            color = if (enabled) color else color.copy(alpha = 0.38f),
        )
    }
}
