package com.wendev.canalguard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Platform fallbacks until bundled Inter and IBM Plex Mono font resources are added.
private val CanalGuardSans = FontFamily.SansSerif
private val CanalGuardMono = FontFamily.Monospace

// Typography scale from docs/UI.MD; see docs/TYPOGRAHY.MD.
object CanalGuardTextStyles {
    val display = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    )

    val title = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    )

    val section = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    )

    val body = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )

    val meta = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val caption = TextStyle(
        fontFamily = CanalGuardSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val numericLarge = TextStyle(
        fontFamily = CanalGuardMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontFeatureSettings = "tnum",
    )

    // Mono meta for coverage percentage and canal count; tabular figures.
    val numericMeta = TextStyle(
        fontFamily = CanalGuardMono,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    )
}

val CanalGuardTypography = Typography(
    displayLarge = CanalGuardTextStyles.display,
    displayMedium = CanalGuardTextStyles.display,
    displaySmall = CanalGuardTextStyles.title,
    headlineLarge = CanalGuardTextStyles.display,
    headlineMedium = CanalGuardTextStyles.title,
    headlineSmall = CanalGuardTextStyles.section,
    titleLarge = CanalGuardTextStyles.title,
    titleMedium = CanalGuardTextStyles.section,
    titleSmall = CanalGuardTextStyles.body.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = CanalGuardTextStyles.body,
    bodyMedium = CanalGuardTextStyles.meta,
    bodySmall = CanalGuardTextStyles.caption,
    labelLarge = CanalGuardTextStyles.section,
    labelMedium = CanalGuardTextStyles.meta,
    labelSmall = CanalGuardTextStyles.caption,
)
