package com.wendev.canalguard.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.ClipboardList
import io.github.wolfeleo2.solaricons.linear.Home
import io.github.wolfeleo2.solaricons.linear.Scanner
import io.github.wolfeleo2.solaricons.linear.Settings

enum class CanalGuardBottomNavTab { Home, Scan, Records, Settings }

/**
 * Flat bottom navigation with four equal-width tabs: surface fill, 1dp top
 * line, 64dp content height plus the navigation bar inset, and 48dp minimum
 * touch targets. The active tab uses waterInk with a 2dp water indicator above
 * its 24dp icon; inactive tabs use inkMuted.
 */
@Composable
fun CanalGuardBottomNav(
    selected: CanalGuardBottomNavTab,
    onSelect: (CanalGuardBottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .selectableGroup(),
        ) {
            CanalGuardBottomNavTab.entries.forEach { tab ->
                val isSelected = selected == tab
                val contentColor = if (isSelected) colors.waterInk else colors.inkMuted
                val glyph = when (tab) {
                    CanalGuardBottomNavTab.Home -> SolarIcons.Linear.Home
                    CanalGuardBottomNavTab.Scan -> SolarIcons.Linear.Scanner
                    CanalGuardBottomNavTab.Records -> SolarIcons.Linear.ClipboardList
                    CanalGuardBottomNavTab.Settings -> SolarIcons.Linear.Settings
                }
                @StringRes val labelRes = when (tab) {
                    CanalGuardBottomNavTab.Home -> R.string.nav_home
                    CanalGuardBottomNavTab.Scan -> R.string.nav_scan
                    CanalGuardBottomNavTab.Records -> R.string.nav_records
                    CanalGuardBottomNavTab.Settings -> R.string.nav_settings
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(tab) },
                        )
                        .semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(if (isSelected) colors.water else Color.Transparent),
                    )
                    Spacer(modifier = Modifier.height(CanalGuardSpacing.xxs))
                    SolarIcon(
                        icon = glyph,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        primaryColor = contentColor,
                    )
                    Spacer(modifier = Modifier.height(CanalGuardSpacing.xxs))
                    CanalGuardMetaText(
                        text = stringResource(labelRes),
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
