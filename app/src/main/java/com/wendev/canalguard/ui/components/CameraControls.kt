package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Flashlight
import io.github.wolfeleo2.solaricons.linear.FlashlightOn

/**
 * 72dp camera shutter: 4dp ink ring (line when disabled) and a 56dp surface
 * disc. The ring and disc are decorative; the button carries the TalkBack label.
 */

@Composable
fun CanalGuardShutter(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    val description = contentDescription ?: stringResource(R.string.shutter_description)
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics {},
        ) {
            val ringWidth = 4.dp.toPx()
            val ringRadius = (size.minDimension - ringWidth) / 2f
            drawCircle(
                color = if (enabled) colors.ink else colors.line,
                radius = ringRadius,
                style = Stroke(width = ringWidth),
            )
            drawCircle(
                color = colors.surface,
                radius = 28.dp.toPx(),
            )
        }
    }
}

/**
 * 48dp torch toggle: filled ink disc with surface flashlight icon when on,
 * outline disc with ink icon when off. TalkBack label defaults to
 * "Torch on" / "Torch off".
 */
@Composable
fun CanalGuardTorchToggle(
    torchOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    val description = contentDescription ?: stringResource(
        if (torchOn) R.string.torch_on else R.string.torch_off,
    )
    val glyphColor = if (torchOn) colors.surface else colors.ink
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (torchOn) colors.ink else Color.Transparent)
            .border(1.dp, if (torchOn) colors.ink else colors.line, CircleShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { this.contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        SolarIcon(
            icon = if (torchOn) SolarIcons.Linear.FlashlightOn else SolarIcons.Linear.Flashlight,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            primaryColor = glyphColor,
        )
    }
}

/** Framing instruction pill shown over the camera preview. */
@Composable
fun CanalGuardFramingHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.pill)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.paper.copy(alpha = 0.9f))
            .padding(
                horizontal = CanalGuardSpacing.md,
                vertical = CanalGuardSpacing.xs,
            ),
    ) {
        CanalGuardBodyText(
            text = text,
            color = colors.ink,
        )
    }
}

/** 40dp full-width ink banner naming the active detection mode. */
@Composable
fun CanalGuardCameraModeBanner(
    mode: DetectionMode,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val label = stringResource(
        when (mode) {
            DetectionMode.Damage -> R.string.mode_damage
            DetectionMode.Waste -> R.string.mode_waste
        },
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(colors.ink),
        contentAlignment = Alignment.Center,
    ) {
        CanalGuardMetaText(
            text = label.uppercase(),
            color = colors.surface,
            maxLines = 1,
            softWrap = false,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
    }
}
