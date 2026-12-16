package com.wendev.canalguard.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

// Brand palettes from docs/UI.MD §1. There is no green in either scheme.
private val LightCanalGuardColorScheme = lightColorScheme(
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

private val DarkCanalGuardColorScheme = darkColorScheme(
    primary = DarkInk,
    onPrimary = DarkSurface,
    primaryContainer = DarkInk,
    onPrimaryContainer = DarkSurface,
    inversePrimary = DarkWaterInk,
    secondary = DarkWaterInk,
    onSecondary = DarkSurface,
    secondaryContainer = DarkInk,
    onSecondaryContainer = DarkSurface,
    tertiary = DarkWaterInk,
    onTertiary = DarkSurface,
    tertiaryContainer = DarkPaper,
    onTertiaryContainer = DarkInk,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkInkMuted,
    surfaceTint = DarkSurface,
    inverseSurface = DarkInk,
    inverseOnSurface = DarkSurface,
    error = DarkSevere,
    onError = DarkSurface,
    errorContainer = DarkSevereTint,
    onErrorContainer = DarkSevere,
    outline = DarkLine,
    outlineVariant = DarkLine,
    scrim = DarkPaper,
    surfaceBright = DarkSurface,
    surfaceDim = DarkPaper,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurface,
    surfaceContainerHighest = DarkSurface,
)

enum class CanalGuardThemeMode { Light, System, Dark }

/**
 * Persists the worker's selected theme mode in SharedPreferences
 * (`canalguard_preferences` / `theme_mode`); defaults to [CanalGuardThemeMode.System].
 */
class ThemePreferences(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var themeMode: CanalGuardThemeMode
        get() {
            val stored = preferences.getString(KEY_THEME_MODE, null)
            return CanalGuardThemeMode.entries.firstOrNull { it.name.equals(stored, ignoreCase = true) }
                ?: CanalGuardThemeMode.System
        }
        set(value) {
            preferences.edit().putString(KEY_THEME_MODE, value.name).apply()
        }

    private companion object {
        const val PREFERENCES_NAME = "canalguard_preferences"
        const val KEY_THEME_MODE = "theme_mode"
    }
}

val LocalCanalGuardColors = staticCompositionLocalOf { LightCanalGuardColors }

val MaterialTheme.canalGuardColors: CanalGuardColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCanalGuardColors.current

@Composable
fun CanalGuardTheme(
    themeMode: CanalGuardThemeMode = CanalGuardThemeMode.System,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        CanalGuardThemeMode.Light -> false
        CanalGuardThemeMode.System -> isSystemInDarkTheme()
        CanalGuardThemeMode.Dark -> true
    }
    val brandColors = if (darkTheme) DarkCanalGuardColors else LightCanalGuardColors
    val colorScheme = if (darkTheme) DarkCanalGuardColorScheme else LightCanalGuardColorScheme
    CompositionLocalProvider(LocalCanalGuardColors provides brandColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CanalGuardTypography,
            shapes = CanalGuardShapes,
            content = content,
        )
    }
}
