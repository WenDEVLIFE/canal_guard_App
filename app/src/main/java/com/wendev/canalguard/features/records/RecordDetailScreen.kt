package com.wendev.canalguard.features.records

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.features.result.DetectionBoxOverlay
import com.wendev.canalguard.features.result.coverageContentDescription
import com.wendev.canalguard.features.result.formatCoveragePercent
import com.wendev.canalguard.repository.RecordSyncState
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCaptionText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardMetricTile
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSeverityChip
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewScanRecord
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Camera

@Composable
public fun RecordDetailScreen(
    record: ScanRecord,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDeletePhoto: (() -> Unit)? = null,
    photoDeleted: Boolean = false,
) {
    val colors = MaterialTheme.canalGuardColors
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = "Record",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
            ) {
                CanalGuardSyncPill(
                    state = recordSyncPillState(record.syncState),
                    text = recordSyncStateLabel(record.syncState),
                )
                if (record.syncState == RecordSyncState.Pending) {
                    CanalGuardMetaText(
                        text = "Not yet on the server.",
                        color = colors.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                RecordPhotoArea(
                    record = record,
                    photoDeleted = photoDeleted,
                )
                if (!photoDeleted && record.photoPath != null && onDeletePhoto != null) {
                    CanalGuardTextButton(
                        text = "Delete photo from this device",
                        color = colors.severe,
                        onClick = { showDeleteConfirm = true },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                CanalGuardTitleText(
                    text = recordVerdict(record),
                    color = colors.ink,
                )
                val severity = record.severity
                if (severity != null) {
                    CanalGuardSeverityChip(
                        severity = severity,
                        label = recordSeverityLabel(severity),
                    )
                } else {
                    CanalGuardMetaText(
                        text = "No severity assessment recorded.",
                        color = colors.inkMuted,
                    )
                }
                record.mode?.let { mode ->
                    CanalGuardMetaText(
                        text = "Scan mode: ${modeLabel(mode)}",
                        color = colors.inkMuted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            ) {
                val detections = record.detections
                val coverage = record.coverage?.toFloat()
                CanalGuardMetricTile(
                    caption = "Detections",
                    value = detections?.toString() ?: "—",
                    contentDescription = if (detections != null) {
                        "Detections, $detections"
                    } else {
                        "Detections, not recorded"
                    },
                    modifier = Modifier.weight(1f),
                )
                CanalGuardMetricTile(
                    caption = "Coverage",
                    value = formatCoveragePercent(coverage),
                    contentDescription = coverageContentDescription(coverage),
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                CanalGuardSectionText(text = "Recommendation")
                val recommendation = record.recommendation?.takeIf { it.isNotBlank() }
                CanalGuardBodyText(
                    text = recommendation ?: "No recommendation recorded.",
                    color = if (recommendation != null) colors.ink else colors.inkMuted,
                )
            }

            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                CanalGuardSectionText(text = "Worker note")
                val note = record.note.trim()
                CanalGuardBodyText(
                    text = note.ifBlank { "No note was added." },
                    color = if (note.isBlank()) colors.inkMuted else colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                )
                CanalGuardMetaText(
                    text = "Records cannot be edited. Scan again to add a correction.",
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = CanalGuardSpacing.sm),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs)) {
                CanalGuardCaptionText(
                    text = "Timestamp: ${formatRecordDay(record.capturedAtMillis)} · ${formatRecordTime(record.capturedAtMillis)}",
                )
                CanalGuardCaptionText(
                    text = "Canal ID: ${record.canalId.ifBlank { "—" }}",
                )
                CanalGuardCaptionText(
                    text = "Model version: ${record.modelVersion?.takeIf { it.isNotBlank() } ?: "—"}",
                )
                CanalGuardCaptionText(
                    text = "App version: ${record.appVersion?.takeIf { it.isNotBlank() } ?: "—"}",
                )
                CanalGuardCaptionText(
                    text = "Record ID: ${record.id}",
                )
                record.schemaVersion?.takeIf { it.isNotBlank() }?.let { schemaVersion ->
                    CanalGuardCaptionText(text = "Schema version: $schemaVersion")
                }
                if (record.syncState == RecordSyncState.Failed) {
                    val lastError = record.lastError?.takeIf { it.isNotBlank() }
                    CanalGuardCaptionText(
                        text = "Last error: ${lastError ?: "Sync failed."}",
                        color = colors.severe,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                CanalGuardSectionText(
                    text = "Delete photo?",
                    color = colors.ink,
                )
            },
            text = {
                CanalGuardBodyText(
                    text = "The photo will be removed from this phone. The scan record stays saved.",
                    color = colors.ink,
                )
            },
            confirmButton = {
                CanalGuardTextButton(
                    text = "Delete photo",
                    color = colors.severe,
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePhoto?.invoke()
                    },
                )
            },
            dismissButton = {
                CanalGuardTextButton(
                    text = "Cancel",
                    onClick = { showDeleteConfirm = false },
                )
            },
            shape = RoundedCornerShape(CanalGuardRadii.sheet),
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.ink,
            tonalElevation = 0.dp,
        )
    }
}

@Composable
private fun RecordPhotoArea(
    record: ScanRecord,
    photoDeleted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.sheet)
    val photoPath = record.photoPath
    val bitmap = remember(photoPath, photoDeleted) {
        if (photoDeleted) {
            null
        } else {
            photoPath?.let { path ->
                runCatching {
                    val file = resolveLocalPhotoFile(path)
                    if (file != null && file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            photoDeleted -> RecordPhotoPlaceholder(
                message = "Photo removed from this device.",
                supporting = "The scan record is still saved.",
            )
            bitmap != null -> Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Captured photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (record.boxes.isNotEmpty()) {
                    DetectionBoxOverlay(
                        imageWidth = bitmap.width,
                        imageHeight = bitmap.height,
                        boxes = record.boxes,
                        severity = record.severity,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
            photoPath != null -> RecordPhotoPlaceholder(
                message = "Photo removed from this device.",
                supporting = "The scan record is still saved.",
            )
            record.hasPhoto -> RecordPhotoPlaceholder(
                message = "Photo is not available on this device.",
                supporting = "Photos stay on this phone.",
            )
            else -> RecordPhotoPlaceholder(
                message = "No photo on this device.",
                supporting = "Photos stay on this phone.",
            )
        }
    }
}

@Composable
private fun RecordPhotoPlaceholder(
    message: String,
    supporting: String,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(
        modifier = Modifier.padding(CanalGuardSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
    ) {
        SolarIcon(
            icon = SolarIcons.Linear.Camera,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            primaryColor = colors.inkMuted,
        )
        CanalGuardMetaText(
            text = message,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
        CanalGuardCaptionText(
            text = supporting,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun recordVerdict(record: ScanRecord): String =
    when (record.status?.trim()?.uppercase()) {
        "NO_TARGET_DEFECTS_DETECTED" -> "No target defect visible in this photo."
        "NO_DAMAGE_DETECTED" -> "No damage detected in this photo."
        "NO_WASTE_DETECTED" -> "No waste detected in this photo."
        else -> when {
            record.severity != null -> "Visible condition recorded"
            else -> "Assessment not recorded"
        }
    }

private fun modeLabel(mode: DetectionMode): String = when (mode) {
    DetectionMode.Damage -> "Damage"
    DetectionMode.Waste -> "Waste"
}

@Preview(name = "Record detail", showBackground = true, widthDp = 360, heightDp = 960)
@Composable
private fun RecordDetailScreenPreview() {
    PreviewSurface {
        RecordDetailScreen(
            record = previewScanRecord(),
            onBack = {},
        )
    }
}

@Preview(name = "Record detail – no assessment", showBackground = true, widthDp = 360, heightDp = 960)
@Composable
private fun RecordDetailScreenNoAssessmentPreview() {
    PreviewSurface {
        RecordDetailScreen(
            record = previewScanRecord(
                id = "insp-009",
                canalName = "",
                locationName = "",
                capturedAtMillis = null,
                severity = null,
                status = null,
                mode = null,
                note = "",
                detections = null,
                coverage = null,
                recommendation = null,
                syncState = RecordSyncState.Failed,
                lastError = "This canal is not on your list. Your supervisor can add it.",
            ),
            onBack = {},
        )
    }
}

@Preview(name = "Record detail – no target", showBackground = true, widthDp = 360, heightDp = 960)
@Composable
private fun RecordDetailScreenNoTargetPreview() {
    PreviewSurface {
        RecordDetailScreen(
            record = previewScanRecord(
                id = "insp-010",
                canalName = "Mabini Drainage Channel",
                severity = null,
                status = "NO_WASTE_DETECTED",
                mode = DetectionMode.Waste,
                note = "",
                detections = 0,
                coverage = 0.0,
                recommendation = "No waste detected in this photo. Continue routine monitoring.",
                syncState = RecordSyncState.Synced,
            ),
            onBack = {},
        )
    }
}

@Preview(name = "Record detail – local photo action", showBackground = true, widthDp = 360, heightDp = 960)
@Composable
private fun RecordDetailScreenLocalPhotoActionPreview() {
    PreviewSurface {
        RecordDetailScreen(
            record = previewScanRecord(
                id = "insp-011",
                photoPath = "file:///nonexistent/canalguard.jpg",
                syncState = RecordSyncState.Synced,
            ),
            onBack = {},
            onDeletePhoto = {},
        )
    }
}
