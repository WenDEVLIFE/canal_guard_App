package com.wendev.canalguard.features.records

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.linear.DocumentText

@Composable
public fun RecordsScreen(
    modifier: Modifier = Modifier,
    onScan: () -> Unit = {},
) {
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Records")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(CanalGuardSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            CanalGuardEmptyState(
                icon = SolarIcons.Linear.DocumentText,
                title = "No scans yet",
                message = "Your saved scans will appear here. Start with Scan canal.",
                actionText = "Scan canal",
                onAction = onScan,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Records", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun RecordsScreenPreview() {
    PreviewSurface {
        RecordsScreen(onScan = {})
    }
}
