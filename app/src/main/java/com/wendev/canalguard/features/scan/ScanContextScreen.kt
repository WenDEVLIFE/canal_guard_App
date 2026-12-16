package com.wendev.canalguard.features.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors
import java.util.UUID

@Composable
public fun ScanContextScreen(
    assignment: Assignment,
    message: String?,
    onBack: () -> Unit,
    onSave: (inspectionId: String, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inspectionId = rememberSaveable { UUID.randomUUID().toString() }
    var note by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = "New investigation",
            navigationIcon = {
                CanalGuardTextButton(text = "Back", onClick = onBack)
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Location: ${assignment.location.name}",
                    style = CanalGuardTextStyles.body,
                    color = colors.ink,
                )
                Text(
                    text = "location_id: ${assignment.locationId}",
                    style = CanalGuardTextStyles.meta,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                )
                Text(
                    text = "investigation_id: ${assignment.id}",
                    style = CanalGuardTextStyles.meta,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                )
            }
            Text(
                text = "Camera and detector modules will attach their result to this context.",
                style = CanalGuardTextStyles.meta,
                color = colors.inkMuted,
            )
            CanalGuardTextField(
                value = note,
                onValueChange = { note = it },
                label = "Worker note",
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp),
            )
            message?.let {
                Text(
                    text = it,
                    style = CanalGuardTextStyles.meta,
                    color = colors.severe,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CanalGuardSpacing.md),
        ) {
            CanalGuardPrimaryButton(
                text = "Save investigation",
                onClick = { onSave(inspectionId, note) },
            )
        }
    }
}

@Preview(name = "Scan context", showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun ScanContextScreenPreview() {
    PreviewSurface {
        ScanContextScreen(
            assignment = previewAssignment(),
            message = null,
            onBack = {},
            onSave = { _, _ -> },
        )
    }
}

@Preview(name = "Scan context – message", showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun ScanContextScreenMessagePreview() {
    PreviewSurface {
        ScanContextScreen(
            assignment = previewAssignment(),
            message = "Could not sync this investigation. Retry when connected; its ID is preserved.",
            onBack = {},
            onSave = { _, _ -> },
        )
    }
}
