package com.wendev.canalguard.features.records

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.wendev.canalguard.firebase.retryOnFirestorePermissionDenied
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import kotlinx.coroutines.tasks.await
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

class RecordRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    suspend fun loadRecords(): RecordLoad {
        val uid = auth.currentUser?.uid ?: error("Sign in to load records.")
        val query = firestore.collection("inspections")
            .whereEqualTo("worker_id", uid)
        val (snapshot, fromCache) = try {
            retryOnFirestorePermissionDenied(auth) { query.get(Source.DEFAULT).await() } to false
        } catch (_: Exception) {
            query.get(Source.CACHE).await() to true
        }
        val records = snapshot.documents
            .map(::mapRecord)
            .sortedWith(recordComparator)
        return RecordLoad(records = records, fromCache = fromCache)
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
