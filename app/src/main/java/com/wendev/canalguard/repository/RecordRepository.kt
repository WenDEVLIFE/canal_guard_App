package com.wendev.canalguard.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.wendev.canalguard.BuildConfig
import com.wendev.canalguard.features.records.LocalPhotoStorageException
import com.wendev.canalguard.features.records.LocalPhotoStore
import com.wendev.canalguard.features.records.LocalRecordStore
import com.wendev.canalguard.features.records.LocalScanRecordEntity
import com.wendev.canalguard.features.result.AssessmentResult
import com.wendev.canalguard.features.result.DetectionOverlay
import com.wendev.canalguard.features.result.decodeDetectionOverlays
import com.wendev.canalguard.features.result.encodeDetectionOverlays
import com.wendev.canalguard.firebase.retryOnFirestorePermissionDenied
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import kotlinx.coroutines.tasks.await
import java.io.IOException
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Date

enum class RecordSyncState { Pending, Synced, Failed }

data class RecordFilter(
    val query: String = "",
    val fromEpochDay: Long? = null,
    val toEpochDay: Long? = null,
)

data class ScanRecord(
    val id: String,
    val canalId: String,
    val canalName: String,
    val locationId: String,
    val locationName: String,
    val capturedAtMillis: Long?,
    val severity: SeverityLevel?,
    val status: String?,
    val mode: DetectionMode?,
    val note: String,
    val detections: Int?,
    val coverage: Double?,
    val hasPhoto: Boolean,
    val photoPath: String? = null,
    val workerId: String?,
    val schemaVersion: String?,
    val modelVersion: String?,
    val appVersion: String?,
    val recommendation: String?,
    val syncState: RecordSyncState,
    val lastError: String?,
    val boxes: List<DetectionOverlay> = emptyList(),
) {
    val displayCanalName: String
        get() = canalName.ifBlank {
            locationName.ifBlank {
                canalId.ifBlank {
                    locationId.ifBlank { "Unnamed canal" }
                }
            }
        }
}

data class RecordLoad(
    val records: List<ScanRecord>,
    val fromCache: Boolean,
)

data class SaveResultRequest(
    val assignment: Assignment,
    val inspectionId: String,
    val photoPath: String?,
    val assessment: AssessmentResult?,
    val note: String,
    val feedbackScore: Int?,
    val feedbackComment: String?,
    val boxes: List<DetectionOverlay> = emptyList(),
)

sealed interface SaveResultOutcome {
    data class Saved(val pendingSync: Boolean) : SaveResultOutcome
    data class Failed(val message: String) : SaveResultOutcome
}

class RecordRepository(
    private val localRecordStore: LocalRecordStore? = null,
    private val localPhotoStore: LocalPhotoStore? = null,
    private val assignmentRepository: AssignmentRepository? = null,
    private val auth: FirebaseAuth? = null,
    private val firestore: FirebaseFirestore? = null,
) {
    suspend fun loadRecords(): RecordLoad {
        val localRows = runCatching { localRecordStore?.records() }.getOrNull().orEmpty()
        val workerUid = auth?.currentUser?.uid
        return try {
            val remote = loadRemoteRecords()
            RecordLoad(
                records = mergeScanRecords(remote.records, localRows, workerUid),
                fromCache = remote.fromCache,
            )
        } catch (error: Exception) {
            if (localRows.isNotEmpty()) {
                RecordLoad(
                    records = mergeScanRecords(emptyList(), localRows, workerUid),
                    fromCache = true,
                )
            } else {
                throw error
            }
        }
    }

    private suspend fun loadRemoteRecords(): RecordLoad {
        val firebaseAuth = auth ?: error("Sign in to load records.")
        val database = firestore ?: error("Records are not configured.")
        val uid = firebaseAuth.currentUser?.uid ?: error("Sign in to load records.")
        val query = database.collection("inspections")
            .whereEqualTo("worker_id", uid)
        val (snapshot, fromCache) = try {
            retryOnFirestorePermissionDenied(firebaseAuth) { query.get(Source.DEFAULT).await() } to false
        } catch (_: Exception) {
            query.get(Source.CACHE).await() to true
        }
        val records = snapshot.documents
            .map(::mapRecord)
            .sortedWith(recordComparator)
        return RecordLoad(records = records, fromCache = fromCache)
    }

    /** Best-effort local Room photo overlay for a Firestore-backed record. */
    suspend fun overlayLocalPhoto(record: ScanRecord): ScanRecord {
        val store = localRecordStore ?: return record
        val local = runCatching { store.record(record.id) }.getOrNull() ?: return record
        val localPhotoPath = local.photoPath?.takeIf { it.isNotBlank() } ?: return record
        return record.copy(
            photoPath = localPhotoPath,
            hasPhoto = true,
            boxes = record.boxes.ifEmpty { decodeDetectionOverlays(local.detectionBoxes) },
        )
    }

    /**
     * Deletes the local photo file and clears the Room `photoPath` while keeping the scan
     * record row (sync state, feedback, assessment) and any remote Firestore record intact.
     */
    suspend fun deleteLocalPhoto(recordId: String) {
        val local = runCatching { localRecordStore?.record(recordId) }.getOrNull()
        val photoPath = local?.photoPath
        if (!photoPath.isNullOrBlank()) {
            runCatching { localPhotoStore?.deleteStoredPhoto(photoPath) }
        }
        if (local != null) {
            runCatching { localRecordStore?.clearPhotoPath(recordId) }
        }
    }

    /** Best-effort cleanup of a pending cache-dir capture on retake/cancel. */
    suspend fun discardPendingCapture(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        runCatching { localPhotoStore?.discardPendingCapture(photoPath) }
    }

    /** Schedules the background queue that drains pending local records when network is available. */
    fun requestSync() {
        localRecordStore?.requestSync()
    }

    suspend fun pendingRecords(limit: Int): List<LocalScanRecordEntity> =
        localRecordStore?.pendingRecords(limit) ?: emptyList()

    suspend fun updateSyncState(id: String, state: String, lastError: String?) {
        localRecordStore?.updateSyncState(id, state, lastError)
    }

    /** Requeues `failed` Room rows as `pending` so the sync worker retries them. */
    suspend fun requeueFailed() {
        localRecordStore?.requeueFailed()
    }

    /**
     * Offline-first save: copies the captured JPEG into private storage, upserts the local
     * Room row, then attempts the direct Firestore write best-effort.
     */
    suspend fun saveResult(request: SaveResultRequest): SaveResultOutcome {
        val store = localRecordStore
            ?: return SaveResultOutcome.Failed("Could not save result. Try again.")

        val assignment = request.assignment
        val inspectionId = request.inspectionId
        val assessment = request.assessment
        val note = request.note
        val record = LocalScanRecordEntity(
            id = inspectionId,
            assignmentId = assignment.id,
            locationId = assignment.locationId,
            canalId = assignment.location.canalId,
            canalName = assignment.location.canalName,
            locationName = assignment.location.name,
            photoPath = request.photoPath,
            verdict = assessment?.verdict?.takeIf { it.isNotBlank() } ?: "Scan captured",
            severity = assessment?.severity?.name,
            status = assessment?.status,
            mode = assessment?.mode?.name,
            detections = assessment?.detections,
            coverage = assessment?.coverage?.toDouble(),
            recommendation = assessment?.recommendation,
            action = assessment?.action,
            note = note,
            feedbackScore = request.feedbackScore,
            feedbackComment = request.feedbackComment,
            schemaVersion = assessment?.schemaVersion,
            modelVersion = assessment?.modelVersion,
            appVersion = assessment?.appVersion ?: BuildConfig.VERSION_NAME,
            createdAtMillis = System.currentTimeMillis(),
            syncState = "pending",
            lastError = null,
            detectionBoxes = encodeDetectionOverlays(request.boxes),
        )

        var finalRecord = record
        if (record.photoPath != null) {
            val photoStore = localPhotoStore
            if (photoStore != null) {
                try {
                    val storedUri = photoStore.storeCapturedPhoto(record.photoPath, record.id)
                    finalRecord = record.copy(photoPath = storedUri)
                } catch (error: LocalPhotoStorageException) {
                    return SaveResultOutcome.Failed(
                        error.message?.takeIf { it.isNotBlank() }
                            ?: "Not enough storage — free some space, then save.",
                    )
                } catch (error: IOException) {
                    return SaveResultOutcome.Failed(
                        error.message?.takeIf { it.isNotBlank() }
                            ?: "Not enough storage — free some space, then save.",
                    )
                }
            }
        }

        try {
            store.save(finalRecord)
        } catch (_: Exception) {
            if (finalRecord.photoPath != record.photoPath) {
                runCatching { localPhotoStore?.deleteStoredPhoto(finalRecord.photoPath) }
            }
            return SaveResultOutcome.Failed("Could not save result. Try again.")
        }

        // Local Room insert succeeded; direct Firestore save is best-effort and writes
        // the full assessment/mode/has_photo payload via the same idempotent sync path.
        val repo = assignmentRepository
        if (repo != null) {
            try {
                repo.syncLocalRecord(finalRecord)
                runCatching { store.updateSyncState(inspectionId, "synced", null) }
                return SaveResultOutcome.Saved(pendingSync = false)
            } catch (error: Exception) {
                val syncError = error.message?.takeIf { it.isNotBlank() } ?: "Could not reach the server."
                runCatching { store.updateSyncState(inspectionId, "pending", syncError) }
                runCatching { store.requestSync() }
                return SaveResultOutcome.Saved(pendingSync = true)
            }
        } else {
            runCatching { store.updateSyncState(inspectionId, "pending", "Not signed in to a backend.") }
            runCatching { store.requestSync() }
            return SaveResultOutcome.Saved(pendingSync = true)
        }
    }

    private fun mapRecord(document: DocumentSnapshot): ScanRecord {
        val data: Map<String, Any?> = document.data ?: emptyMap<String, Any?>()
        val assessment = asMap(data["assessment"])
        val locationId = asString(data["location_id"], data["locationId"]) ?: ""
        val canalId = asString(data["canal_id"], data["canalId"]) ?: locationId
        val rawSyncState = asString(data["sync_state"], data["syncState"])
            ?.trim()
            ?.lowercase()
            .orEmpty()
        val syncState = when (rawSyncState) {
            "failed" -> RecordSyncState.Failed
            "synced", "accepted" -> RecordSyncState.Synced
            else -> RecordSyncState.Pending
        }
        return ScanRecord(
            id = document.id,
            canalId = canalId,
            canalName = asString(data["canal_name"], data["canalName"]) ?: "",
            locationId = locationId,
            locationName = asString(data["location_name"], data["locationName"]) ?: "",
            capturedAtMillis = parseTimestampMillis(data["captured_at"])
                ?: parseTimestampMillis(data["capturedAt"]),
            severity = parseSeverity(
                asString(assessment?.get("severity"), data["severity"]),
            ),
            status = asString(assessment?.get("status"), data["status"])
                ?.trim()
                ?.uppercase()
                ?.takeIf { it.isNotEmpty() },
            mode = parseMode(asString(data["mode"], data["scan_mode"])),
            note = asString(data["worker_note"], data["note"]) ?: "",
            detections = parseDetections(data, assessment),
            coverage = parseCoverage(data, assessment),
            hasPhoto = data["has_photo"] == true || data["hasPhoto"] == true,
            photoPath = null,
            workerId = asString(data["worker_id"], data["workerId"], data["worker"]),
            schemaVersion = asString(data["schema_version"], data["schemaVersion"]),
            modelVersion = asString(data["model_version"], data["modelVersion"]),
            appVersion = asString(data["app_version"], data["appVersion"]),
            recommendation = asString(
                assessment?.get("recommendation"),
                data["recommendation"],
            ),
            syncState = syncState,
            lastError = asString(data["last_error"], data["lastError"]),
        )
    }
}

internal fun LocalScanRecordEntity.toScanRecord(workerUid: String?): ScanRecord = ScanRecord(
    id = id,
    canalId = canalId?.takeIf { it.isNotBlank() } ?: locationId,
    canalName = canalName.orEmpty(),
    locationId = locationId,
    locationName = locationName.orEmpty(),
    capturedAtMillis = createdAtMillis,
    severity = parseSeverity(severity),
    status = status,
    mode = parseMode(mode),
    note = note,
    detections = detections,
    coverage = coverage,
    hasPhoto = !photoPath.isNullOrBlank(),
    photoPath = photoPath,
    workerId = workerUid,
    schemaVersion = schemaVersion,
    modelVersion = modelVersion,
    appVersion = appVersion,
    recommendation = recommendation,
    syncState = parseLocalSyncState(syncState),
    lastError = lastError,
    boxes = decodeDetectionOverlays(detectionBoxes),
)

internal fun mergeScanRecords(
    remote: List<ScanRecord>,
    local: List<LocalScanRecordEntity>,
    workerUid: String?,
): List<ScanRecord> {
    val localById = local.associateBy { it.id }
    val remoteIds = remote.mapTo(HashSet()) { it.id }
    val merged = mutableListOf<ScanRecord>()
    remote.forEach { remoteRecord ->
        val localRecord = localById[remoteRecord.id]?.toScanRecord(workerUid)
        merged += if (localRecord != null) {
            mergeLocalWithRemote(localRecord, remoteRecord)
        } else {
            remoteRecord
        }
    }
    local.forEach { entity ->
        if (entity.id !in remoteIds) {
            merged += entity.toScanRecord(workerUid)
        }
    }
    return merged.sortedWith(recordComparator)
}

private fun mergeLocalWithRemote(local: ScanRecord, remote: ScanRecord): ScanRecord = ScanRecord(
    id = remote.id,
    canalId = local.canalId.ifBlank { remote.canalId },
    canalName = local.canalName.ifBlank { remote.canalName },
    locationId = local.locationId.ifBlank { remote.locationId },
    locationName = local.locationName.ifBlank { remote.locationName },
    capturedAtMillis = local.capturedAtMillis ?: remote.capturedAtMillis,
    severity = local.severity ?: remote.severity,
    status = local.status?.takeIf { it.isNotBlank() } ?: remote.status,
    mode = local.mode ?: remote.mode,
    note = local.note.ifBlank { remote.note },
    detections = local.detections ?: remote.detections,
    coverage = local.coverage ?: remote.coverage,
    hasPhoto = local.hasPhoto || remote.hasPhoto,
    photoPath = local.photoPath?.takeIf { it.isNotBlank() } ?: remote.photoPath,
    workerId = local.workerId?.takeIf { it.isNotBlank() } ?: remote.workerId,
    schemaVersion = local.schemaVersion?.takeIf { it.isNotBlank() } ?: remote.schemaVersion,
    modelVersion = local.modelVersion?.takeIf { it.isNotBlank() } ?: remote.modelVersion,
    appVersion = local.appVersion?.takeIf { it.isNotBlank() } ?: remote.appVersion,
    recommendation = local.recommendation?.takeIf { it.isNotBlank() } ?: remote.recommendation,
    syncState = local.syncState,
    lastError = local.lastError,
    boxes = local.boxes.ifEmpty { remote.boxes },
)

private fun parseLocalSyncState(raw: String?): RecordSyncState = when (raw?.trim()?.lowercase()) {
    "failed" -> RecordSyncState.Failed
    "synced" -> RecordSyncState.Synced
    else -> RecordSyncState.Pending
}

private val recordComparator: Comparator<ScanRecord> =
    compareByDescending<ScanRecord> { it.capturedAtMillis ?: Long.MIN_VALUE }
        .thenByDescending { it.id }

private fun asMap(value: Any?): Map<*, *>? = value as? Map<*, *>

private fun asString(vararg values: Any?): String? =
    values.firstNotNullOfOrNull { value ->
        (value as? String)?.takeIf { it.isNotBlank() }
    }

private fun asNumber(vararg values: Any?): Double? =
    values.firstNotNullOfOrNull { value ->
        (value as? Number)?.toDouble()?.takeIf { it.isFinite() }
    }

private fun parseSeverity(raw: String?): SeverityLevel? = when (raw?.trim()?.lowercase()) {
    "severe" -> SeverityLevel.Severe
    "moderate" -> SeverityLevel.Moderate
    "minor" -> SeverityLevel.Minor
    "inconclusive" -> SeverityLevel.Inconclusive
    else -> null
}

private fun parseMode(raw: String?): DetectionMode? {
    val normalized = raw?.trim()?.lowercase().orEmpty()
    return when {
        normalized.contains("waste") -> DetectionMode.Waste
        normalized.contains("damage") -> DetectionMode.Damage
        else -> null
    }
}

private fun parseDetections(data: Map<String, Any?>, assessment: Map<*, *>?): Int? {
    val classCounts = asMap(data["class_counts"]) ?: asMap(assessment?.get("class_counts"))
    if (classCounts != null) {
        val total = classCounts.values.sumOf { value ->
            (value as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: 0.0
        }
        return total.toInt()
    }
    return asNumber(
        data["detections"],
        data["detection_count"],
        assessment?.get("detections"),
    )?.toInt()
}

private fun parseCoverage(data: Map<String, Any?>, assessment: Map<*, *>?): Double? =
    asNumber(
        data["coverage_ratio"],
        data["coverage"],
        assessment?.get("coverage_ratio"),
        assessment?.get("coverage"),
    )

private fun parseTimestampMillis(value: Any?): Long? = when (value) {
    is Timestamp -> value.toDate().time
    is Date -> value.time
    is Number -> {
        val raw = value.toLong()
        if (raw > 100_000_000_000L) raw else raw * 1000L
    }
    is String -> {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            null
        } else {
            runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
                    .getOrNull()
        }
    }
    else -> null
}
