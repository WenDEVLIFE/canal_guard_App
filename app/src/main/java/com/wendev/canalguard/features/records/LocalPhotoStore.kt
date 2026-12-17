package com.wendev.canalguard.features.records

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Raised when a captured photo cannot be copied into app-private storage. */
class LocalPhotoStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Local-only storage for captured scan photos.
 *
 * Privacy: photos remain in the app-private `filesDir/photos` directory and are never uploaded.
 * Room stores only a local `file://` URI in `scan_records.photoPath`; Firestore sync writes a
 * `has_photo` boolean and never sends the URI, path, or image bytes.
 */
class LocalPhotoStore(context: Context) {
    private val appContext = context.applicationContext
    private val photosDir = File(appContext.filesDir, "photos")

    /**
     * Copies (or moves) the captured JPEG at [sourcePath] into app-private `filesDir/photos`
     * as `<inspectionId>.jpg` and returns its `file://` URI. Returns null when no source exists.
     * Throws [LocalPhotoStorageException] on storage failure so the caller can keep the result
     * on screen for retry. A cache-dir source is removed only after a successful copy.
     */
    suspend fun storeCapturedPhoto(sourcePath: String?, inspectionId: String): String? =
        withContext(Dispatchers.IO) {
            val source = resolveLocalPhotoFile(sourcePath) ?: return@withContext null
            if (!source.exists()) return@withContext null
            if (source.isInside(photosDir)) {
                return@withContext runCatching { source.canonicalFile.toURI().toString() }
                    .getOrElse { source.toURI().toString() }
            }
            if (!photosDir.exists() && !photosDir.mkdirs()) {
                throw LocalPhotoStorageException(STORAGE_ERROR_MESSAGE)
            }

            val safeId = sanitizeInspectionId(inspectionId)
            val destination = File(photosDir, "$safeId.jpg")
            val temp = File(photosDir, "$safeId.${System.nanoTime()}.tmp")
            try {
                source.inputStream().use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
                try {
                    Files.move(
                        temp.toPath(),
                        destination.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        temp.toPath(),
                        destination.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }
            } catch (error: IOException) {
                runCatching { temp.delete() }
                throw LocalPhotoStorageException(STORAGE_ERROR_MESSAGE, error)
            }

            // Clean up only temporary camera captures; never touch arbitrary/private sources.
            runCatching {
                if (source.isInside(appContext.cacheDir) && source.exists()) {
                    source.delete()
                }
            }

            destination.toURI().toString()
        }

    /**
     * Deletes a stored photo only when it resolves inside app-private `filesDir/photos`.
     * Returns true when a file was deleted; false for missing files or paths outside the
     * private photo directory. Never throws for a missing file.
     */
    suspend fun deleteStoredPhoto(photoUriOrPath: String?): Boolean = withContext(Dispatchers.IO) {
        val file = resolveLocalPhotoFile(photoUriOrPath) ?: return@withContext false
        if (!file.isInside(photosDir)) return@withContext false
        try {
            if (file.exists()) file.delete() else false
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Removes a pending camera capture from `cacheDir` (retake/cancel cleanup). No-op for
     * paths outside the cache, private stored photos, or missing files.
     */
    suspend fun discardPendingCapture(photoPath: String?) {
        withContext(Dispatchers.IO) {
            val file = resolveLocalPhotoFile(photoPath) ?: return@withContext
            if (!file.isInside(appContext.cacheDir)) return@withContext
            runCatching { if (file.exists()) file.delete() }
        }
    }

    private companion object {
        const val STORAGE_ERROR_MESSAGE = "Not enough storage — free some space, then save."
    }
}

/** Resolves a `file://` URI or raw filesystem path into a [File]; blank/null yields null. */
fun resolveLocalPhotoFile(photoUriOrPath: String?): File? {
    val raw = photoUriOrPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val path = if (raw.startsWith("file:", ignoreCase = true)) {
        Uri.parse(raw).path ?: return null
    } else {
        raw
    }
    return path.takeIf { it.isNotBlank() }?.let(::File)
}

private fun sanitizeInspectionId(inspectionId: String): String {
    val sanitized = inspectionId.replace(Regex("[^A-Za-z0-9._-]"), "_")
    return if (sanitized.isBlank() || sanitized == "." || sanitized == "..") "scan" else sanitized
}

private fun File.isInside(directory: File): Boolean = runCatching {
    val canonicalFile = canonicalPath
    val canonicalDir = directory.canonicalPath
    canonicalFile == canonicalDir || canonicalFile.startsWith(canonicalDir + File.separator)
}.getOrDefault(false)
