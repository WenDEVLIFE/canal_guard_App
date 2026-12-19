package com.wendev.canalguard.features.result

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.BuildConfig
import com.wendev.canalguard.assessment.DetectionAssessment
import com.wendev.canalguard.assessment.NonTargetSubjectException
import com.wendev.canalguard.features.records.resolveLocalPhotoFile
import com.wendev.canalguard.inference.DetectorInference
import com.wendev.canalguard.inference.ImagePreprocessor
import com.wendev.canalguard.inference.InferenceModel
import com.wendev.canalguard.inference.ModelAssets
import com.wendev.canalguard.inference.ModelLifecycleException
import com.wendev.canalguard.inference.PixelChannelOrder
import com.wendev.canalguard.inference.PreprocessedImage
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.SaveResultOutcome
import com.wendev.canalguard.repository.SaveResultRequest
import com.wendev.canalguard.security.ScanSubjectGuard
import com.wendev.canalguard.security.ScanSubjectResult
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.worker.AppNavigator
import com.wendev.canalguard.worker.AppUiMessenger
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val NON_TARGET_SUBJECT_ERROR =
    "This photo is not a canal structure or waste subject. Faces, people, and animals are not scanned. Retake the photo."
internal const val SUBJECT_VERIFY_FAILED_ERROR =
    "Could not verify this photo. Retake the photo and try again."
internal const val SCANNER_UNAVAILABLE_ERROR =
    "Scanner unavailable — contact your supervisor."
internal const val SCAN_INCOMPLETE_ERROR =
    "Scan did not complete — retake"

private const val MAX_ANALYSIS_DIMENSION = 1024

data class ResultUiState(
    val assessment: AssessmentResult? = null,
    val boxes: List<DetectionOverlay> = emptyList(),
    val isAssessing: Boolean = false,
    val assessmentError: String? = null,
    val note: String = "",
    val feedbackScore: Int? = null,
    val feedbackComment: String = "",
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

private data class AnalysisOutcome(
    val result: AssessmentResult,
    val overlays: List<DetectionOverlay>,
)

class ResultViewModel(
    private val assignment: Assignment,
    private val inspectionId: String,
    private val photoPath: String?,
    private val recordRepository: RecordRepository,
    private val navigator: AppNavigator,
    private val messenger: AppUiMessenger,
    private val scanSubjectGuard: ScanSubjectGuard,
    private val detectorInference: DetectorInference,
    private val mode: DetectionMode,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    init {
        runAssessment()
    }

    private fun runAssessment() {
        val path = photoPath
        if (path.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isAssessing = false,
                    assessment = null,
                    boxes = emptyList(),
                    assessmentError = SCAN_INCOMPLETE_ERROR,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isAssessing = true,
                assessment = null,
                boxes = emptyList(),
                assessmentError = null,
            )
        }
        viewModelScope.launch {
            try {
                val subjectResult = try {
                    scanSubjectGuard.inspectPhoto(path)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    ScanSubjectResult.Unavailable("verification_failed")
                }
                when (subjectResult) {
                    ScanSubjectResult.Allowed -> Unit
                    is ScanSubjectResult.Blocked -> {
                        _uiState.update {
                            it.copy(
                                isAssessing = false,
                                assessment = null,
                                boxes = emptyList(),
                                assessmentError = NON_TARGET_SUBJECT_ERROR,
                            )
                        }
                        return@launch
                    }
                    is ScanSubjectResult.Unavailable -> {
                        _uiState.update {
                            it.copy(
                                isAssessing = false,
                                assessment = null,
                                boxes = emptyList(),
                                assessmentError = SUBJECT_VERIFY_FAILED_ERROR,
                            )
                        }
                        return@launch
                    }
                }

                val outcome = analyze(path)
                _uiState.update {
                    it.copy(
                        isAssessing = false,
                        assessment = outcome.result,
                        boxes = outcome.overlays,
                        assessmentError = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: NonTargetSubjectException) {
                _uiState.update {
                    it.copy(
                        isAssessing = false,
                        assessment = null,
                        boxes = emptyList(),
                        assessmentError = NON_TARGET_SUBJECT_ERROR,
                    )
                }
            } catch (_: ModelLifecycleException) {
                _uiState.update {
                    it.copy(
                        isAssessing = false,
                        assessment = null,
                        boxes = emptyList(),
                        assessmentError = SCANNER_UNAVAILABLE_ERROR,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isAssessing = false,
                        assessment = null,
                        boxes = emptyList(),
                        assessmentError = SCAN_INCOMPLETE_ERROR,
                    )
                }
            }
        }
    }

    private suspend fun analyze(path: String): AnalysisOutcome {
        val bitmap = withContext(Dispatchers.IO) { decodeSampledBitmap(path) }
            ?: throw IOException("Could not decode captured photo.")
        val preprocessed: PreprocessedImage = try {
            withContext(Dispatchers.Default) {
                ImagePreprocessor.preprocess(
                    bitmap = bitmap,
                    channelOrder = PixelChannelOrder.Rgb,
                )
            }
        } finally {
            bitmap.recycle()
        }

        val inferenceModel = when (mode) {
            DetectionMode.Damage -> InferenceModel.Damage
            DetectionMode.Waste -> InferenceModel.Waste
        }
        val (detectionResult, overlays) = withContext(Dispatchers.Default) {
            val detections = detectorInference.detect(inferenceModel, preprocessed)
            val boxes = DetectionOverlayMapper.toOverlays(
                detections = detections,
                model = inferenceModel,
                sourceWidth = preprocessed.sourceWidth,
                sourceHeight = preprocessed.sourceHeight,
            )
            val result = DetectionAssessment.assess(
                model = inferenceModel,
                detections = detections,
                sourceWidth = preprocessed.sourceWidth,
                sourceHeight = preprocessed.sourceHeight,
            )
            result to boxes
        }
        return AnalysisOutcome(
            result = AssessmentResultMapper.toUiResult(
                result = detectionResult,
                model = inferenceModel,
                modelVersion = ModelAssets.assetPath(inferenceModel),
                appVersion = BuildConfig.VERSION_NAME,
                schemaVersion = "1",
            ),
            overlays = overlays,
        )
    }

    private fun decodeSampledBitmap(path: String): Bitmap? {
        val file = resolveLocalPhotoFile(path) ?: return null
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_ANALYSIS_DIMENSION) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    fun updateNote(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun updateFeedbackScore(score: Int) {
        if (score !in 0..10) return
        _uiState.update { it.copy(feedbackScore = score) }
    }

    fun updateFeedbackComment(comment: String) {
        _uiState.update { it.copy(feedbackComment = comment) }
    }

    fun retake() {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            recordRepository.discardPendingCapture(photoPath)
            navigator.retakeScan(assignment)
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isAssessing || state.assessmentError != null) return

        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val outcome = recordRepository.saveResult(
                SaveResultRequest(
                    assignment = assignment,
                    inspectionId = inspectionId,
                    photoPath = photoPath,
                    assessment = state.assessment,
                    note = state.note.trim(),
                    feedbackScore = state.feedbackScore,
                    feedbackComment = state.feedbackComment.trim().ifBlank { null },
                    boxes = state.boxes,
                ),
            )
            when (outcome) {
                is SaveResultOutcome.Saved -> {
                    _uiState.update { it.copy(isSaving = false) }
                    navigator.openDashboard(
                        if (outcome.pendingSync) {
                            "Result saved on this device. Sync pending."
                        } else {
                            "Result saved."
                        },
                    )
                }
                is SaveResultOutcome.Failed -> {
                    _uiState.update { it.copy(isSaving = false, saveError = outcome.message) }
                    messenger.showAlert("Could not save result", outcome.message)
                }
            }
        }
    }
}
