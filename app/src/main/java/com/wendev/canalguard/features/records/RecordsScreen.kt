package com.wendev.canalguard.features.records

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
public fun RecordsScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Records")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(CanalGuardSpacing.md),
        ) {
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                CanalGuardBodyText(
                    text = "No scans yet. Start with Scan canal.",
                    color = colors.ink,
                )
            }
        }
    }
}

@Preview(name = "Records", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun RecordsScreenPreview() {
    PreviewSurface {
        RecordsScreen()
    }
}
