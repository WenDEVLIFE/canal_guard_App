package com.wendev.canalguard.ui.previews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardAlertDialog
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardBottomNav
import com.wendev.canalguard.ui.components.CanalGuardBottomNavTab
import com.wendev.canalguard.ui.components.CanalGuardCameraModeBanner
import com.wendev.canalguard.ui.components.CanalGuardCaptionText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardCoverageBar
import com.wendev.canalguard.ui.components.CanalGuardDisplayText
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardFilterChip
import com.wendev.canalguard.ui.components.CanalGuardFramingHint
import com.wendev.canalguard.ui.components.CanalGuardLogo
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardMetricTile
import com.wendev.canalguard.ui.components.CanalGuardModeSegmentedControl
import com.wendev.canalguard.ui.components.CanalGuardNoteRow
import com.wendev.canalguard.ui.components.CanalGuardNumericLargeText
import com.wendev.canalguard.ui.components.CanalGuardNumericMetaText
import com.wendev.canalguard.ui.components.CanalGuardPasswordField
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardRecordRow
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSeverityChip
import com.wendev.canalguard.ui.components.CanalGuardShutter
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.CanalGuardTorchToggle
import com.wendev.canalguard.ui.components.CanalGuardWordmark
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.linear.ClipboardList

@Preview(name = "Logo", showBackground = true, widthDp = 360, heightDp = 120)
@Composable
private fun CanalGuardLogoPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            CanalGuardLogo()
            CanalGuardWordmark()
        }
    }
}

@Preview(name = "Buttons – primary", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun CanalGuardPrimaryButtonsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardPrimaryButton(text = "Start scan", onClick = {})
            CanalGuardPrimaryButton(text = "Saving…", onClick = {}, loading = true)
            CanalGuardPrimaryButton(text = "Unavailable", onClick = {}, enabled = false)
        }
    }
}

@Preview(name = "Buttons – secondary and text", showBackground = true, widthDp = 360, heightDp = 260)
@Composable
private fun CanalGuardSecondaryAndTextButtonsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardSecondaryButton(text = "Retry sync", onClick = {})
            CanalGuardSecondaryButton(text = "Unavailable", onClick = {}, enabled = false)
            CanalGuardTextButton(text = "Refresh assignments", onClick = {})
            CanalGuardTextButton(text = "Learn more", onClick = {}, underlined = true)
        }
    }
}

@Preview(name = "Text field", showBackground = true, widthDp = 360, heightDp = 190)
@Composable
private fun CanalGuardTextFieldPreview() {
    PreviewSurface {
        var email by remember { mutableStateOf("worker@canalguard.ph") }
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Text field – error", showBackground = true, widthDp = 360, heightDp = 200)
@Composable
private fun CanalGuardTextFieldErrorPreview() {
    PreviewSurface {
        var email by remember { mutableStateOf("worker@") }
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                error = "Enter a valid email address.",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Password field", showBackground = true, widthDp = 360, heightDp = 150)
@Composable
private fun CanalGuardPasswordFieldPreview() {
    PreviewSurface {
        var password by remember { mutableStateOf("canal-pass-2026") }
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardPasswordField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Severity chips", showBackground = true, widthDp = 360, heightDp = 150)
@Composable
private fun CanalGuardSeverityChipsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                CanalGuardSeverityChip(SeverityLevel.Severe, "Severe")
                CanalGuardSeverityChip(SeverityLevel.Moderate, "Moderate")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                CanalGuardSeverityChip(SeverityLevel.Minor, "Minor")
                CanalGuardSeverityChip(SeverityLevel.Inconclusive, "Inconclusive")
            }
        }
    }
}

@Preview(name = "Metric tile", showBackground = true, widthDp = 360, heightDp = 150)
@Composable
private fun CanalGuardMetricTilePreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(CanalGuardSpacing.md)) {
            CanalGuardMetricTile(
                caption = "Inspections today",
                value = "12",
                modifier = Modifier.fillMaxWidth(),
                contentDescription = "Inspections today, 12",
            )
        }
    }
}

@Preview(name = "Coverage bar", showBackground = true, widthDp = 360, heightDp = 100)
@Composable
private fun CanalGuardCoverageBarPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardCoverageBar(progress = 0.42f, percentageText = "42%")
        }
    }
}

@Preview(name = "Mode segmented control", showBackground = true, widthDp = 360, heightDp = 120)
@Composable
private fun CanalGuardModeSegmentedControlPreview() {
    PreviewSurface {
        var mode by remember { mutableStateOf(DetectionMode.Damage) }
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardModeSegmentedControl(selected = mode, onSelect = { mode = it })
        }
    }
}

@Preview(name = "Sync pills", showBackground = true, widthDp = 360, heightDp = 160)
@Composable
private fun CanalGuardSyncPillsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
            CanalGuardSyncPill(state = SyncPillState.Offline, text = "Offline · cached")
            CanalGuardSyncPill(state = SyncPillState.Synced, text = "Synced")
            CanalGuardSyncPill(state = SyncPillState.Failed, text = "Sync failed")
        }
    }
}

@Preview(name = "Top app bar", showBackground = true, widthDp = 360, heightDp = 120)
@Composable
private fun CanalGuardTopAppBarPreview() {
    PreviewSurface {
        CanalGuardTopAppBar(
            title = "Assigned work",
            onBack = {},
            trailingIcon = {
                CanalGuardTitleText(text = "…")
            },
        )
    }
}

@Preview(name = "Bottom navigation", showBackground = true, widthDp = 360, heightDp = 120)
@Composable
private fun CanalGuardBottomNavPreview() {
    PreviewSurface {
        CanalGuardBottomNav(
            selected = CanalGuardBottomNavTab.Home,
            onSelect = {},
        )
    }
}

@Preview(name = "Filter chips", showBackground = true, widthDp = 360, heightDp = 110)
@Composable
private fun CanalGuardFilterChipsPreview() {
    PreviewSurface {
        var selected by remember { mutableStateOf(true) }
        Row(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CanalGuardFilterChip(
                label = "Open",
                selected = selected,
                onClick = { selected = true },
            )
            CanalGuardFilterChip(
                label = "In progress",
                selected = !selected,
                onClick = { selected = false },
            )
        }
    }
}

@Preview(name = "Camera controls", showBackground = true, widthDp = 360, heightDp = 400)
@Composable
private fun CanalGuardCameraControlsPreview() {
    PreviewSurface {
        var torchOn by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            CanalGuardCameraModeBanner(mode = DetectionMode.Damage)
            CanalGuardFramingHint(text = "Fit the outfall inside the frame")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CanalGuardTorchToggle(torchOn = torchOn, onToggle = { torchOn = !torchOn })
                CanalGuardShutter(onClick = {})
                CanalGuardShutter(onClick = {}, enabled = false)
            }
            CanalGuardCameraModeBanner(mode = DetectionMode.Waste)
        }
    }
}

@Preview(name = "Note row", showBackground = true, widthDp = 360, heightDp = 100)
@Composable
private fun CanalGuardNoteRowPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(CanalGuardSpacing.md)) {
            CanalGuardNoteRow(
                label = "Worker note",
                value = "Outfall blocked by plastic debris",
                onClick = {},
            )
        }
    }
}

@Preview(name = "Record rows", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CanalGuardRecordRowsPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardRecordRow(
                canalName = "Barangay 1 Canal",
                timestamp = "Today, 09:14",
                severity = SeverityLevel.Severe,
                severityLabel = "Severe",
                onClick = {},
                syncText = "Pending sync",
                syncState = SyncPillState.Offline,
            )
            CanalGuardRecordRow(
                canalName = "Poblacion Main Canal",
                timestamp = "Yesterday, 16:40",
                severity = SeverityLevel.Minor,
                severityLabel = "Minor",
                onClick = {},
                syncText = "Synced",
                syncState = SyncPillState.Synced,
            )
        }
    }
}

@Preview(name = "Card", showBackground = true, widthDp = 360, heightDp = 180)
@Composable
private fun CanalGuardCardPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                CanalGuardSectionText(text = "Static summary")
                CanalGuardMetaText(text = "Site details and context.")
            }
            CanalGuardCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {},
            ) {
                CanalGuardTitleText(text = "Open assignment")
            }
        }
    }
}

@Preview(name = "Empty state", showBackground = true, widthDp = 360, heightDp = 360)
@Composable
private fun CanalGuardEmptyStatePreview() {
    PreviewSurface {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(CanalGuardSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            CanalGuardEmptyState(
                icon = SolarIcons.Linear.ClipboardList,
                title = "No assignments yet",
                message = "No assigned work right now. Your supervisor will assign work; refresh when connected.",
                actionText = "Refresh",
                onAction = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Alert dialog", showBackground = true, widthDp = 360, heightDp = 360)
@Composable
private fun CanalGuardAlertDialogPreview() {
    PreviewSurface {
        CanalGuardAlertDialog(
            title = "Signed in",
            message = "Your worker session is active.",
            onDismissRequest = {},
        )
    }
}

@Preview(name = "Typography", showBackground = true, widthDp = 360, heightDp = 480)
@Composable
private fun CanalGuardTypographyPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
            CanalGuardDisplayText(text = "Display")
            CanalGuardTitleText(text = "Title")
            CanalGuardSectionText(text = "Section")
            CanalGuardBodyText(text = "Body")
            CanalGuardMetaText(text = "Meta")
            CanalGuardCaptionText(text = "Caption")
            CanalGuardNumericLargeText(text = "32.5")
            CanalGuardNumericMetaText(text = "42% · 12 canals")
        }
    }
}
