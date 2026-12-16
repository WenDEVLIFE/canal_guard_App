package com.wendev.canalguard.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.ui.components.CanalGuardCaptionText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewWorkerProfile
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
fun ProfileScreen(
    profile: WorkerProfile?,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = "Profile",
            onBack = onBack,
        )
        when {
            isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(CanalGuardSpacing.md),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                ) {
                    CircularProgressIndicator(color = colors.waterInk)
                    CanalGuardMetaText(
                        text = "Loading profile…",
                        color = colors.inkMuted,
                    )
                }
            }
            error != null -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(CanalGuardSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CanalGuardMetaText(
                    text = error,
                    color = colors.severe,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(CanalGuardSpacing.md))
                CanalGuardSecondaryButton(
                    text = "Try again",
                    onClick = onRetry,
                )
            }
            profile != null -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(CanalGuardSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
            ) {
                ProfileHero(profile = profile)
                CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsValueRow(label = "Name", value = profile.name)
                    SettingsValueRow(label = "Email", value = profile.email)
                    SettingsValueRow(
                        label = "Role",
                        value = profile.role.replaceFirstChar { it.uppercase() },
                    )
                    SettingsValueRow(
                        label = "Account",
                        value = if (profile.enabled) "Active" else "Disabled",
                    )
                    SettingsValueRow(label = "Worker ID", value = profile.uid)
                }
            }
        }
    }
}

@Composable
private fun ProfileHero(
    profile: WorkerProfile,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.sheet)
    val role = profile.role.replaceFirstChar { it.uppercase() }
    val accountStatus = if (profile.enabled) "Active" else "Disabled"
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.waterInk)
            .padding(CanalGuardSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            CanalGuardTitleText(
                text = profileInitials(profile),
                color = colors.waterInk,
                maxLines = 1,
                softWrap = false,
            )
        }
        CanalGuardTitleText(
            text = profile.name,
            color = colors.surface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        CanalGuardMetaText(
            text = profile.email,
            color = colors.surface.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        CanalGuardCaptionText(
            text = "$role · $accountStatus",
            color = colors.surface.copy(alpha = 0.8f),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(name = "Profile", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun ProfileScreenPreview() {
    PreviewSurface {
        ProfileScreen(
            profile = previewWorkerProfile(),
            isLoading = false,
            error = null,
            onRetry = {},
            onBack = {},
        )
    }
}

@Preview(name = "Profile – loading", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ProfileScreenLoadingPreview() {
    PreviewSurface {
        ProfileScreen(
            profile = null,
            isLoading = true,
            error = null,
            onRetry = {},
            onBack = {},
        )
    }
}

@Preview(name = "Profile – error", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ProfileScreenErrorPreview() {
    PreviewSurface {
        ProfileScreen(
            profile = null,
            isLoading = false,
            error = "Could not load your profile. Try again.",
            onRetry = {},
            onBack = {},
        )
    }
}
