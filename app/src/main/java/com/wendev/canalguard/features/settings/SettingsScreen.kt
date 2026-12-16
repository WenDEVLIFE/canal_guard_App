package com.wendev.canalguard.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.BuildConfig
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardFilterChip
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewWorkerProfile
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.InfoCircle
import io.github.wolfeleo2.solaricons.linear.LockPassword
import io.github.wolfeleo2.solaricons.linear.Logout
import io.github.wolfeleo2.solaricons.linear.Palette
import io.github.wolfeleo2.solaricons.linear.User

@Composable
public fun SettingsScreen(
    profile: WorkerProfile? = null,
    isLoadingProfile: Boolean = false,
    themeMode: CanalGuardThemeMode = CanalGuardThemeMode.System,
    isSigningOut: Boolean = false,
    onThemeChange: (CanalGuardThemeMode) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenChangePassword: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Settings")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            SettingsProfileHeader(
                profile = profile,
                isLoading = isLoadingProfile,
                onClick = onOpenProfile,
            )
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                SettingsMenuRow(
                    label = "Profile",
                    icon = SolarIcons.Linear.User,
                    supporting = "Worker account",
                    onClick = onOpenProfile,
                )
                SettingsDivider()
                SettingsMenuRow(
                    label = "Change password",
                    icon = SolarIcons.Linear.LockPassword,
                    supporting = "Update password",
                    onClick = onOpenChangePassword,
                )
                SettingsDivider()
                SettingsMenuRow(
                    label = "About the app",
                    icon = SolarIcons.Linear.InfoCircle,
                    supporting = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = onOpenAbout,
                )
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(CanalGuardRadii.control))
                            .background(colors.paper),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Linear.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            primaryColor = colors.waterInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
                    ) {
                        CanalGuardSectionText(
                            text = "Theme",
                            color = colors.ink,
                            maxLines = 1,
                        )
                        CanalGuardMetaText(
                            text = "Choose Light, System, or Dark.",
                            color = colors.inkMuted,
                            maxLines = 2,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(CanalGuardSpacing.xs))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
                ) {
                    CanalGuardFilterChip(
                        label = "Light",
                        selected = themeMode == CanalGuardThemeMode.Light,
                        onClick = { onThemeChange(CanalGuardThemeMode.Light) },
                    )
                    CanalGuardFilterChip(
                        label = "System",
                        selected = themeMode == CanalGuardThemeMode.System,
                        onClick = { onThemeChange(CanalGuardThemeMode.System) },
                    )
                    CanalGuardFilterChip(
                        label = "Dark",
                        selected = themeMode == CanalGuardThemeMode.Dark,
                        onClick = { onThemeChange(CanalGuardThemeMode.Dark) },
                    )
                }
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                SettingsMenuRow(
                    label = if (isSigningOut) "Signing out…" else "Sign out",
                    icon = SolarIcons.Linear.Logout,
                    supporting = null,
                    onClick = onSignOut,
                    enabled = !isSigningOut,
                    showChevron = false,
                    tint = colors.severe,
                    iconBackground = colors.severeTint,
                )
            }
        }
    }
}

@Preview(name = "Settings", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenPreview() {
    PreviewSurface {
        SettingsScreen(
            profile = previewWorkerProfile(),
            onSignOut = {},
        )
    }
}

@Preview(name = "Settings – loading profile", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenLoadingPreview() {
    PreviewSurface {
        SettingsScreen(
            profile = null,
            isLoadingProfile = true,
            onSignOut = {},
        )
    }
}

@Preview(name = "Settings – signing out", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenSigningOutPreview() {
    PreviewSurface {
        SettingsScreen(
            profile = previewWorkerProfile(),
            isSigningOut = true,
            onSignOut = {},
        )
    }
}
