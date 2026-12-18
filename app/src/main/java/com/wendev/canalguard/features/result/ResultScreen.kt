package com.wendev.canalguard.features.result

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.features.records.resolveLocalPhotoFile
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardFilterChip
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardMetricTile
import com.wendev.canalguard.ui.components.CanalGuardNoteRow
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSeverityChip
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Camera
import io.github.wolfeleo2.solaricons.linear.DocumentText
import kotlin.math.max

/**
 * Result & assessment display: photo preview (45% of the available viewport),
 * assessment verdict/severity/category badges/metrics/recommendation/action,
 * worker note dialog, optional NPS-style feedback (0–10 + comment), and a
 * sticky Save action.
 *
 * All state is hoisted by the caller. A null [assessment] is shown honestly as
 * "Assessment unavailable" rather than fabricating metrics or copy.
 */
@Composable
public fun ResultScreen(
    assignment: Assignment,
    photoPath: String?,
    assessment: AssessmentResult?,
    boxes: List<DetectionOverlay> = emptyList(),
    isAssessing: Boolean = false,
    assessmentError: String? = null,
    note: String = "",
    feedbackScore: Int? = null,
    feedbackComment: String = "",
    isSaving: Boolean = false,
    onNoteChange: (String) -> Unit = {},
    onFeedbackScoreChange: (Int) -> Unit = {},
    onFeedbackCommentChange: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onRetake: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var draftNote by rememberSaveable { mutableStateOf("") }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper),
    ) {
        val photoHeight = maxHeight * 0.45f
        Column(modifier = Modifier.fillMaxSize()) {
            CanalGuardTopAppBar(
                title = "Result",
                onBack = onRetake,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(CanalGuardSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
            ) {
                ResultPhotoArea(
                    photoPath = photoPath,
                    photoHeight = photoHeight,
                    boxes = boxes,
                    severity = assessment?.severity,
                )
                when {
                    isAssessing -> AssessingCard()
                    assessmentError != null -> AssessmentErrorCard(
                        error = assessmentError,
                        onRetake = onRetake,
                    )
                    assessment == null -> AssessmentUnavailableCard()
                    else -> AssessmentDetails(assessment = assessment)
                }
                CanalGuardNoteRow(
                    label = "Note",
                    value = note.ifBlank { "Add a note" },
                    onClick = {
                        draftNote = note
                        showNoteDialog = true
                    },
                )
                FeedbackCard(
                    feedbackScore = feedbackScore,
                    feedbackComment = feedbackComment,
                    onFeedbackScoreChange = onFeedbackScoreChange,
                    onFeedbackCommentChange = onFeedbackCommentChange,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paper)
                    .padding(CanalGuardSpacing.md),
            ) {
                CanalGuardPrimaryButton(
                    text = "Save",
                    onClick = onSave,
                    loading = isSaving,
                    enabled = !isSaving && !isAssessing && assessmentError == null,
                )
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = {
                CanalGuardSectionText(
                    text = "Worker note",
                    color = colors.ink,
                )
            },
            text = {
                CanalGuardTextField(
                    value = draftNote,
                    onValueChange = { draftNote = it },
                    label = "Worker note",
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp),
                )
            },
            confirmButton = {
                CanalGuardTextButton(
                    text = "Done",
                    onClick = {
                        onNoteChange(draftNote)
                        showNoteDialog = false
                    },
                )
            },
            dismissButton = {
                CanalGuardTextButton(
                    text = "Cancel",
                    onClick = { showNoteDialog = false },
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
private fun ResultPhotoArea(
    photoPath: String?,
    photoHeight: Dp,
    boxes: List<DetectionOverlay> = emptyList(),
    severity: SeverityLevel? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.sheet)
    val density = LocalDensity.current
    val targetHeightPx = with(density) { photoHeight.roundToPx() }.coerceAtLeast(1)
    val targetWidthPx = with(density) { 360.dp.roundToPx() }
    val photo = remember(photoPath, targetHeightPx, targetWidthPx) {
        val path = photoPath?.takeIf { it.isNotBlank() } ?: return@remember null
        runCatching { decodeSampledBitmap(path, targetWidthPx, targetHeightPx) }.getOrNull()
    }
    val strokeColor = when (severity) {
        SeverityLevel.Severe -> colors.severe
        SeverityLevel.Moderate -> colors.moderate
        SeverityLevel.Minor -> colors.minor
        SeverityLevel.Inconclusive, null -> colors.inkMuted
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(photoHeight)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = "Captured photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (boxes.isNotEmpty()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val scale = max(
                        size.width / photo.width.toFloat(),
                        size.height / photo.height.toFloat(),
                    )
                    val displayedWidth = photo.width.toFloat() * scale
                    val displayedHeight = photo.height.toFloat() * scale
                    val offsetX = (size.width - displayedWidth) / 2f
                    val offsetY = (size.height - displayedHeight) / 2f
                    boxes.forEach { box ->
                        val left = offsetX + box.left * displayedWidth
                        val top = offsetY + box.top * displayedHeight
                        val right = offsetX + box.right * displayedWidth
                        val bottom = offsetY + box.bottom * displayedHeight
                        val boxWidth = right - left
                        val boxHeight = bottom - top
                        if (boxWidth > 0f && boxHeight > 0f) {
                            val topLeft = Offset(left, top)
                            val boxSize = Size(boxWidth, boxHeight)
                            drawRect(
                                color = colors.surface,
                                topLeft = topLeft,
                                size = boxSize,
                                style = Stroke(width = 4.dp.toPx()),
                            )
                            drawRect(
                                color = strokeColor,
                                topLeft = topLeft,
                                size = boxSize,
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                    }
                }
            }
        } else {
            val hasPath = !photoPath.isNullOrBlank()
            Column(
                modifier = Modifier.padding(CanalGuardSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
            ) {
                SolarIcon(
                    icon = if (hasPath) SolarIcons.Linear.Camera else SolarIcons.Linear.DocumentText,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    primaryColor = colors.inkMuted,
                )
                CanalGuardMetaText(
                    text = if (hasPath) {
                        "Photo preview unavailable on this device."
                    } else {
                        "No photo captured."
                    },
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
    val file = resolveLocalPhotoFile(path) ?: return null
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (
        bounds.outWidth / sampleSize >= reqWidth * 2 ||
        bounds.outHeight / sampleSize >= reqHeight * 2
    ) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(file.absolutePath, options)
}

@Composable
private fun AssessingCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.canalGuardColors
    CanalGuardCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = colors.waterInk,
                strokeWidth = 2.dp,
            )
            CanalGuardBodyText(
                text = "Assessing…",
                color = colors.ink,
            )
        }
    }
}

@Composable
private fun AssessmentErrorCard(
    error: String,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val message = error.takeIf { it.isNotBlank() } ?: "Scan did not complete — retake"
    CanalGuardCard(modifier = modifier.fillMaxWidth()) {
        CanalGuardSectionText(
            text = message,
            color = colors.severe,
        )
        CanalGuardBodyText(
            text = "This scan was not saved. Retake the photo to try again.",
            color = colors.inkMuted,
            modifier = Modifier.padding(top = CanalGuardSpacing.xs),
        )
        CanalGuardSecondaryButton(
            text = "Retake photo",
            onClick = onRetake,
            modifier = Modifier.padding(top = CanalGuardSpacing.sm),
        )
    }
}

@Composable
private fun AssessmentUnavailableCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.canalGuardColors
    CanalGuardCard(modifier = modifier.fillMaxWidth()) {
        CanalGuardSectionText(
            text = "Assessment unavailable",
            color = colors.ink,
        )
        CanalGuardBodyText(
            text = "No assessment result is available for this scan. You can still add a note and save this scan on this device.",
            color = colors.inkMuted,
            modifier = Modifier.padding(top = CanalGuardSpacing.xs),
        )
    }
}

@Composable
private fun AssessmentDetails(
    assessment: AssessmentResult,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val noTargetVerdict = neutralVerdictForStatus(assessment.status)
    val isNoTarget = noTargetVerdict != null
    val verdict = assessment.verdict.takeIf { it.isNotBlank() }
        ?: noTargetVerdict
        ?: "Visible condition recorded"
    val categories = remember(assessment.categories) { assessment.categories.distinct() }
    val detections = assessment.detections
    val coverage = assessment.coverage
    val recommendation = assessment.recommendation?.takeIf { it.isNotBlank() }
    val action = assessment.action?.takeIf { it.isNotBlank() }
    val severity = assessment.severity?.takeIf { !isNoTarget }
    val mode = assessment.mode

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
            CanalGuardTitleText(
                text = verdict,
                color = colors.ink,
                maxLines = 3,
            )
            if (severity != null || mode != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
                ) {
                    if (severity != null) {
                        CanalGuardSeverityChip(
                            severity = severity,
                            label = severity.name,
                        )
                    }
                    if (mode != null) {
                        CanalGuardMetaText(
                            text = "Mode: ${assessmentModeLabel(mode)}",
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (categories.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    categories.forEach { category ->
                        DetectionCategoryBadge(category = category)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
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

        Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs)) {
            CanalGuardSectionText(text = "Recommendation")
            CanalGuardBodyText(
                text = recommendation ?: "No recommendation recorded.",
                color = if (recommendation != null) colors.ink else colors.inkMuted,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs)) {
            CanalGuardSectionText(text = "Action")
            CanalGuardBodyText(
                text = action ?: "No action recorded.",
                color = if (action != null) colors.ink else colors.inkMuted,
            )
        }
    }
}

@Composable
private fun FeedbackCard(
    feedbackScore: Int?,
    feedbackComment: String,
    onFeedbackScoreChange: (Int) -> Unit,
    onFeedbackCommentChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    CanalGuardCard(modifier = modifier.fillMaxWidth()) {
        CanalGuardSectionText(
            text = "Feedback",
            color = colors.ink,
        )
        CanalGuardBodyText(
            text = "How likely are you to recommend CanalGuard to another field worker?",
            color = colors.ink,
            modifier = Modifier.padding(top = CanalGuardSpacing.xs),
        )
        CanalGuardMetaText(
            text = "0 = Not likely · 10 = Very likely",
            color = colors.inkMuted,
            modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CanalGuardSpacing.xs)
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
            for (score in 0..10) {
                CanalGuardFilterChip(
                    label = score.toString(),
                    selected = feedbackScore == score,
                    onClick = { onFeedbackScoreChange(score) },
                    modifier = Modifier.widthIn(min = 48.dp),
                )
            }
        }
        CanalGuardTextField(
            value = feedbackComment,
            onValueChange = onFeedbackCommentChange,
            label = "Feedback comment (optional)",
            singleLine = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CanalGuardSpacing.xs)
                .heightIn(min = 96.dp),
        )
    }
}

internal fun neutralVerdictForStatus(status: String?): String? =
    when (status?.trim()?.uppercase()) {
        "NO_TARGET_DEFECTS_DETECTED" -> "No target defect visible in this photo."
        "NO_DAMAGE_DETECTED" -> "No damage detected in this photo."
        "NO_WASTE_DETECTED" -> "No waste detected in this photo."
        else -> null
    }

private fun assessmentModeLabel(mode: DetectionMode): String = when (mode) {
    DetectionMode.Damage -> "Damage"
    DetectionMode.Waste -> "Waste"
}

private fun previewAssessment(): AssessmentResult = AssessmentResult(
    verdict = "Possible damage detected",
    severity = SeverityLevel.Moderate,
    detections = 3,
    coverage = 0.124f,
    recommendation = "Professional structural inspection advised.",
    action = "Cordon off the area and report the finding to the barangay engineer.",
    categories = listOf(
        DetectionCategory.Damage,
        DetectionCategory.Waste,
        DetectionCategory.Metal,
    ),
    mode = DetectionMode.Damage,
    schemaVersion = "1.0",
    modelVersion = "damage-int8-v1",
    appVersion = "1.0",
)

@Preview(name = "Result – populated", showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun ResultScreenPopulatedPreview() {
    PreviewSurface {
        ResultScreen(
            assignment = previewAssignment(),
            photoPath = null,
            assessment = previewAssessment(),
            note = "Visible crack along the lower wall near the outfall.",
            feedbackScore = 8,
            feedbackComment = "Clear steps and easy to use on site.",
        )
    }
}

@Preview(name = "Result – no assessment", showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun ResultScreenNoAssessmentPreview() {
    PreviewSurface {
        ResultScreen(
            assignment = previewAssignment(),
            photoPath = null,
            assessment = null,
        )
    }
}

@Preview(name = "Result – assessing", showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun ResultScreenAssessingPreview() {
    PreviewSurface {
        ResultScreen(
            assignment = previewAssignment(),
            photoPath = null,
            assessment = null,
            isAssessing = true,
        )
    }
}

@Preview(name = "Result – error", showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun ResultScreenErrorPreview() {
    PreviewSurface {
        ResultScreen(
            assignment = previewAssignment(),
            photoPath = null,
            assessment = null,
            assessmentError = "Scan did not complete — retake",
        )
    }
}

@Preview(name = "Result – no target", showBackground = true, widthDp = 360, heightDp = 1000)
@Composable
private fun ResultScreenNoTargetPreview() {
    PreviewSurface {
        ResultScreen(
            assignment = previewAssignment(),
            photoPath = null,
            assessment = AssessmentResult(
                verdict = "No waste detected in this photo.",
                severity = null,
                status = "NO_WASTE_DETECTED",
                detections = 0,
                coverage = 0f,
                recommendation = "No waste detected in this photo. Continue routine monitoring.",
                action = "Continue routine monitoring and re-inspect on the next scheduled visit.",
                categories = emptyList(),
                mode = DetectionMode.Waste,
                schemaVersion = "1.0",
                modelVersion = "waste-int8-v1",
                appVersion = "1.0",
            ),
        )
    }
}
