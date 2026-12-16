package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.canalGuardColors

/** App name in the `display` style, marked as a heading for TalkBack. */
@Composable
fun CanalGuardWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
) {
    CanalGuardDisplayText(
        text = stringResource(R.string.app_name),
        color = color,
        modifier = modifier,
    )
}

/**
 * Brand lockup: the app's icon mark (rounded WaterInk tile with the launcher
 * foreground artwork) beside the wordmark. The mark is decorative; only the
 * wordmark is exposed to accessibility.
 */
@Composable
fun CanalGuardLogo(
    modifier: Modifier = Modifier,
    showMark: Boolean = true,
) {
    val colors = MaterialTheme.canalGuardColors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
    ) {
        if (showMark) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(CanalGuardRadii.control))
                    .background(colors.waterInk)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(100.dp),
                )
            }
        }
    }
}

@Preview(name = "Wordmark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun CanalGuardLogoPreview() {
    CanalGuardTheme(themeMode = CanalGuardThemeMode.Light) {
        CanalGuardLogo(showMark = true)
    }
}