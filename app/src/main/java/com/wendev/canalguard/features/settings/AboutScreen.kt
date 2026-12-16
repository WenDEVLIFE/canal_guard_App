package com.wendev.canalguard.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.BuildConfig
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardLogo
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = "About the app",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CanalGuardLogo(modifier = Modifier.padding(vertical = CanalGuardSpacing.xs))
            CanalGuardBodyText(
                text = "Field inspection tool for barangay workers. Capture canal conditions and keep every inspection tied to its assigned location.",
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            CanalGuardMetaText(
                text = "This app reports what a detector saw in one photograph. It does not certify structural safety, hydraulic capacity, or repair requirements.",
                color = colors.inkMuted,
                modifier = Modifier.fillMaxWidth(),
            )
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                SettingsValueRow(label = "App version", value = BuildConfig.VERSION_NAME)
                SettingsValueRow(label = "Model version", value = "Not bundled")
                SettingsValueRow(label = "Schema version", value = "Pending")
                SettingsValueRow(label = "Language", value = "English")
                SettingsValueRow(label = "Pending sync", value = "0")
            }
        }
    }
}

@Preview(name = "About the app", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun AboutScreenPreview() {
    PreviewSurface {
        AboutScreen(onBack = {})
    }
}
