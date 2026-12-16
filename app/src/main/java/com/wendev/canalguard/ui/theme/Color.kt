package com.wendev.canalguard.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Brand palette from docs/UI.MD §1. There is no green in the palette.
val Paper = Color(0xFFF7F6F3)
val Surface = Color(0xFFFFFFFF)
val Line = Color(0xFFC9C6BF)
val Ink = Color(0xFF12181B)
val InkMuted = Color(0xFF475569)
val Water = Color(0xFF0E7C86)
val WaterInk = Color(0xFF0B5F66)
val Severe = Color(0xFF8C1D18)
val Moderate = Color(0xFF7A4300)
val Minor = Color(0xFF234E7A)

// 12% tint fills for severity chips and containers.
val SevereTint = Color(0x1F8C1D18)
val ModerateTint = Color(0x1F7A4300)
val MinorTint = Color(0x1F234E7A)

@Immutable
data class CanalGuardColors(
    val paper: Color = Paper,
    val surface: Color = Surface,
    val line: Color = Line,
    val ink: Color = Ink,
    val inkMuted: Color = InkMuted,
    val water: Color = Water,
    val waterInk: Color = WaterInk,
    val severe: Color = Severe,
    val moderate: Color = Moderate,
    val minor: Color = Minor,
    val severeTint: Color = SevereTint,
    val moderateTint: Color = ModerateTint,
    val minorTint: Color = MinorTint,
) {
    // Semantic aliases: danger (damage), warning (waste), neutral (metal/other).
    val danger: Color get() = severe
    val warning: Color get() = moderate
    val neutral: Color get() = inkMuted
}

val LightCanalGuardColors = CanalGuardColors()
