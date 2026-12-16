package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.AltArrowLeft

/**
 * 56dp top app bar on paper with an optional 48dp navigation slot over the
 * leading edge, a trailing icon slot, and a 1dp line separator. Flat by design
 * (no elevation).
 *
 * Pass [onBack] to render the shared [CanalGuardBackButton]; a custom
 * [navigationIcon] slot takes precedence when both are supplied.
 */
@Composable
fun CanalGuardTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    val hasNavigation = navigationIcon != null || onBack != null
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paper),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(
                    start = if (hasNavigation) CanalGuardSpacing.xs else CanalGuardSpacing.md,
                    end = if (trailingIcon != null) CanalGuardSpacing.xs else CanalGuardSpacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasNavigation) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (navigationIcon != null) {
                        navigationIcon()
                    } else if (onBack != null) {
                        CanalGuardBackButton(onClick = onBack)
                    }
                }
            }
            CanalGuardTitleText(
                text = title,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailingIcon != null) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    trailingIcon()
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

/**
 * 48dp circular back button for top app bars: Solar Icons Linear
 * `AltArrowLeft` at 24dp in `ink`. The button carries the TalkBack label
 * (defaults to `nav_back`, "Back"); the icon itself is decorative.
 */
@Composable
fun CanalGuardBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.nav_back),
) {
    val colors = MaterialTheme.canalGuardColors
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        SolarIcon(
            icon = SolarIcons.Linear.AltArrowLeft,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            primaryColor = colors.ink,
        )
    }
}
