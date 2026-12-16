package com.wendev.canalguard.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.AltArrowRight
import io.github.wolfeleo2.solaricons.linear.User

/** Read-only 56dp label/value row: muted meta label on the left, ink value on the right. */
@Composable
fun SettingsValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CanalGuardMetaText(
            text = label,
            color = colors.inkMuted,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
        CanalGuardBodyText(
            text = value,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Modern 56dp clickable settings menu row (Role.Button, merged for TalkBack):
 * optional 32dp tinted icon container, ink label with optional muted supporting
 * line, and a decorative 16dp trailing chevron.
 */
@Composable
fun SettingsMenuRow(
    label: String,
    icon: SolarIcon? = null,
    supporting: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    tint: Color? = null,
    iconBackground: Color? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    val resolvedTint = tint ?: colors.waterInk
    val resolvedIconBackground = iconBackground ?: colors.paper
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = CanalGuardSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(CanalGuardRadii.control))
                    .background(resolvedIconBackground),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    primaryColor = if (enabled) resolvedTint else colors.inkMuted,
                )
            }
            Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
        ) {
            CanalGuardBodyText(
                text = label,
                color = if (enabled) colors.ink else colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                CanalGuardMetaText(
                    text = supporting,
                    color = colors.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(CanalGuardSpacing.xxs))
            SolarIcon(
                icon = SolarIcons.Linear.AltArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                primaryColor = colors.inkMuted,
            )
        }
    }
}

/** Uppercase 1–2 character initials derived from a worker's name or email. */
internal fun profileInitials(profile: WorkerProfile): String {
    val nameParts = profile.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val initials = when {
        nameParts.size >= 2 -> "${nameParts.first().first()}${nameParts[1].first()}"
        nameParts.size == 1 -> nameParts.first().take(1)
        else -> profile.email.trim().take(1)
    }
    return initials.uppercase().ifEmpty { "W" }
}

/**
 * Brand hero card for the Settings menu: tappable profile summary with avatar
 * initials (or loading/user glyph), name and email, and trailing chevron.
 */
@Composable
fun SettingsProfileHeader(
    profile: WorkerProfile?,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.sheet)
    val title = profile?.name ?: if (isLoading) "Loading profile…" else "Worker account"
    val supporting = profile?.email ?: if (isLoading) {
        "Fetching your profile…"
    } else {
        "Tap to view profile"
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.waterInk)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 20.dp, vertical = CanalGuardSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    profile != null -> CanalGuardTitleText(
                        text = profileInitials(profile),
                        color = colors.waterInk,
                        maxLines = 1,
                        softWrap = false,
                    )
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = colors.waterInk,
                        strokeWidth = 2.dp,
                    )
                    else -> SolarIcon(
                        icon = SolarIcons.Linear.User,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        primaryColor = colors.waterInk,
                    )
                }
            }
            Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
            ) {
                CanalGuardTitleText(
                    text = title,
                    color = colors.surface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CanalGuardMetaText(
                    text = supporting,
                    color = colors.surface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
            SolarIcon(
                icon = SolarIcons.Linear.AltArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                primaryColor = colors.surface,
            )
        }
    }
}

/** 1dp `line` divider for grouped settings rows. */
@Composable
fun SettingsDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.canalGuardColors.line),
    )
}
