package com.wendev.canalguard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

// Single fixed light brand palette from docs/UI.MD §1.
private val CanalGuardColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Surface,
    primaryContainer = Ink,
    onPrimaryContainer = Surface,
    inversePrimary = WaterInk,
    secondary = WaterInk,
    onSecondary = Surface,
    secondaryContainer = Ink,
    onSecondaryContainer = Surface,
    tertiary = WaterInk,
    onTertiary = Surface,
    tertiaryContainer = Paper,
    onTertiaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Surface,
    onSurfaceVariant = InkMuted,
    surfaceTint = Surface,
    inverseSurface = Ink,
    inverseOnSurface = Surface,
    error = Severe,
    onError = Surface,
    errorContainer = SevereTint,
    onErrorContainer = Severe,
    outline = Line,
    outlineVariant = Line,
    scrim = Ink,
    surfaceBright = Surface,
    surfaceDim = Paper,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Surface,
)

val LocalCanalGuardColors = staticCompositionLocalOf { LightCanalGuardColors }

val MaterialTheme.canalGuardColors: CanalGuardColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCanalGuardColors.current

@Composable
fun CanalGuardTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCanalGuardColors provides LightCanalGuardColors) {
        MaterialTheme(
            colorScheme = CanalGuardColorScheme,
            typography = CanalGuardTypography,
            shapes = CanalGuardShapes,
            content = content,
        )
    }
}
