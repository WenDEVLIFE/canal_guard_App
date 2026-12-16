package com.wendev.canalguard.ui.previews

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.canalGuardColors

/** Shared wrapper for previews: applies the light CanalGuard theme on the paper surface. */
@Composable
fun PreviewSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    CanalGuardTheme(themeMode = CanalGuardThemeMode.Light) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.canalGuardColors.paper,
            content = content,
        )
    }
}
