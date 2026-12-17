package com.wendev.canalguard.repository

import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Repository boundary for persisted worker preferences. */
class SettingsRepository(private val themePreferences: ThemePreferences) {
    private val _themeMode = MutableStateFlow(themePreferences.themeMode)
    val themeMode: StateFlow<CanalGuardThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: CanalGuardThemeMode) {
        themePreferences.themeMode = mode
        _themeMode.value = mode
    }
}
