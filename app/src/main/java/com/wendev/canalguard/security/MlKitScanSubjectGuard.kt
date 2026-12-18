package com.wendev.canalguard.security

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.wendev.canalguard.features.records.resolveLocalPhotoFile
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * ML Kit backed [ScanSubjectGuard].
 *
 * Runs entirely on-device with bundled offline models: face detection (fast mode, no
 * landmarks/contours/classification) rejects faces/people, and image labeling rejects
 * animal content. The guard only decides allow/block: it performs no face recognition,
 * no identity matching, and keeps no face templates or biometric data. Photos are read
 * from local app storage only and are never uploaded or stored by the guard.
 *
 * Any unreadable photo or verification error fails closed as
 * [ScanSubjectResult.Unavailable] so a scan cannot be saved without a successful check.
 */
class MlKitScanSubjectGuard(context: Context) : ScanSubjectGuard {
    private val appContext = context.applicationContext

    private val faceDetector: FaceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
                .setMinFaceSize(0.1f)
                .build()
        )
    }

    private val labeler: ImageLabeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.6f)
                .build()
        )
    }

    override suspend fun inspectPhoto(photoPath: String?): ScanSubjectResult {
        return try {
            withContext(Dispatchers.IO) {
                val file = resolveLocalPhotoFile(photoPath)
                    ?: return@withContext ScanSubjectResult.Unavailable("missing_photo")
                if (!file.exists()) {
                    return@withContext ScanSubjectResult.Unavailable("missing_photo")
                }
                val input = createInputImage(file)
                    ?: return@withContext ScanSubjectResult.Unavailable("unreadable_photo")

                val faces = faceDetector.process(input).await()
                if (faces.isNotEmpty()) {
                    return@withContext ScanSubjectResult.Blocked(
                        listOf(AiSubjectPolicy.FACE_OR_PERSON_REASON)
                    )
                }

                val labels = labeler.process(input).await()
                val reasons = AiSubjectPolicy.blockedLabelReasons(labels.map { it.text })
                if (reasons.isNotEmpty()) {
                    ScanSubjectResult.Blocked(reasons)
                } else {
                    ScanSubjectResult.Allowed
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            ScanSubjectResult.Unavailable("verification_failed")
        }
    }

    private fun createInputImage(file: File): InputImage? {
        return try {
            InputImage.fromFilePath(appContext, Uri.fromFile(file))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            InputImage.fromBitmap(bitmap, 0)
        }
    }
}
