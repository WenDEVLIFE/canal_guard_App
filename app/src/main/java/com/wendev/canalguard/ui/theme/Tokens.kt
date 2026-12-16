package com.wendev.canalguard.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Spacing scale from docs/UI.MD §2. No values outside this set.
object CanalGuardSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp
}

// Radii from docs/UI.MD §2: 12dp controls/buttons/fields, 16dp cards/sheets/hero, 999dp pills.
object CanalGuardRadii {
    val control: Dp = 12.dp
    val sheet: Dp = 16.dp
    val pill: Dp = 999.dp
}

val CanalGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(CanalGuardRadii.control),
    small = RoundedCornerShape(CanalGuardRadii.control),
    medium = RoundedCornerShape(CanalGuardRadii.control),
    large = RoundedCornerShape(CanalGuardRadii.sheet),
    extraLarge = RoundedCornerShape(CanalGuardRadii.sheet),
)
