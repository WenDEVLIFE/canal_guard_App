package com.wendev.canalguard.repository

import com.wendev.canalguard.features.records.LocalScanRecordEntity
import com.wendev.canalguard.features.result.DetectionOverlay
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordMergeTest {

    private fun localEntity(
        id: String = "local-1",
        assignmentId: String = "assignment-1",
        locationId: String = "location-1",
        canalId: String? = "canal-1",
        canalName: String? = "Local canal",
        locationName: String? = "Local location",
        photoPath: String? = "file:///photos/local-1.jpg",
        verdict: String = "Scan captured",
        severity: String? = "Minor",
        status: String? = "POSSIBLE_DAMAGE_DETECTED",
        mode: String? = "Damage",
        detections: Int? = 2,
        coverage: Double? = 0.1,
        recommendation: String? = "Local recommendation",
        action: String? = "STRUCTURAL_INSPECTION",
        note: String = "local note",
        feedbackScore: Int? = 8,
        feedbackComment: String? = "Good",
        schemaVersion: String? = "1",
        modelVersion: String? = "local-model",
        appVersion: String? = "local-app",
        createdAtMillis: Long = 2_000L,
        syncState: String = "pending",
        lastError: String? = null,
        detectionBoxes: String? = null,
    ): LocalScanRecordEntity = LocalScanRecordEntity(
        id = id,
        assignmentId = assignmentId,
        locationId = locationId,
        canalId = canalId,
        canalName = canalName,
        locationName = locationName,
        photoPath = photoPath,
        verdict = verdict,
        severity = severity,
        status = status,
        mode = mode,
        detections = detections,
        coverage = coverage,
        recommendation = recommendation,
        action = action,
        note = note,
        feedbackScore = feedbackScore,
        feedbackComment = feedbackComment,
        schemaVersion = schemaVersion,
        modelVersion = modelVersion,
        appVersion = appVersion,
        createdAtMillis = createdAtMillis,
        syncState = syncState,
        lastError = lastError,
        detectionBoxes = detectionBoxes,
    )

    private fun remoteRecord(
        id: String = "remote-1",
        canalId: String = "remote-canal",
        canalName: String = "Remote canal",
        locationId: String = "remote-location-id",
        locationName: String = "Remote location",
        capturedAtMillis: Long? = 1_000L,
        severity: SeverityLevel? = SeverityLevel.Severe,
        status: String? = "REMOTE_STATUS",
        mode: DetectionMode? = DetectionMode.Damage,
        note: String = "remote note",
        detections: Int? = 4,
        coverage: Double? = 0.3,
        hasPhoto: Boolean = false,
        photoPath: String? = null,
        workerId: String? = "remote-worker",
        schemaVersion: String? = "remote-schema",
        modelVersion: String? = "remote-model",
        appVersion: String? = "remote-app",
        recommendation: String? = "Remote recommendation",
        syncState: RecordSyncState = RecordSyncState.Synced,
        lastError: String? = null,
        boxes: List<DetectionOverlay> = emptyList(),
    ): ScanRecord = ScanRecord(
        id = id,
        canalId = canalId,
        canalName = canalName,
        locationId = locationId,
        locationName = locationName,
        capturedAtMillis = capturedAtMillis,
        severity = severity,
        status = status,
        mode = mode,
        note = note,
        detections = detections,
        coverage = coverage,
        hasPhoto = hasPhoto,
        photoPath = photoPath,
        workerId = workerId,
        schemaVersion = schemaVersion,
        modelVersion = modelVersion,
        appVersion = appVersion,
        recommendation = recommendation,
        syncState = syncState,
        lastError = lastError,
        boxes = boxes,
    )

    @Test
    fun toScanRecord_mapsDamageEntity() {
        val entity = localEntity(
            syncState = "pending",
            lastError = "Offline",
        )

        val record = entity.toScanRecord("worker-uid")

        assertEquals("local-1", record.id)
        assertEquals("canal-1", record.canalId)
        assertEquals("Local canal", record.canalName)
        assertEquals("location-1", record.locationId)
        assertEquals("Local location", record.locationName)
        assertEquals(2_000L, record.capturedAtMillis)
        assertEquals(SeverityLevel.Minor, record.severity)
        assertEquals("POSSIBLE_DAMAGE_DETECTED", record.status)
        assertEquals(DetectionMode.Damage, record.mode)
        assertEquals("local note", record.note)
        assertEquals(2, record.detections)
        assertEquals(0.1, record.coverage!!, 0.0)
        assertTrue(record.hasPhoto)
        assertEquals("file:///photos/local-1.jpg", record.photoPath)
        assertEquals("worker-uid", record.workerId)
        assertEquals("1", record.schemaVersion)
        assertEquals("local-model", record.modelVersion)
        assertEquals("local-app", record.appVersion)
        assertEquals("Local recommendation", record.recommendation)
        assertEquals(RecordSyncState.Pending, record.syncState)
        assertEquals("Offline", record.lastError)
    }

    @Test
    fun toScanRecord_mapsWasteEntityAndFallsBackCanalIdToLocationId() {
        val entity = localEntity(
            canalId = "   ",
            severity = "severe",
            status = "POSSIBLE_WASTE_DETECTED",
            mode = "Waste",
            photoPath = null,
            syncState = "failed",
            lastError = "This assignment is no longer available.",
        )

        val record = entity.toScanRecord("worker-uid")

        assertEquals("location-1", record.canalId)
        assertEquals(SeverityLevel.Severe, record.severity)
        assertEquals(DetectionMode.Waste, record.mode)
        assertFalse(record.hasPhoto)
        assertNull(record.photoPath)
        assertEquals(RecordSyncState.Failed, record.syncState)
        assertEquals("This assignment is no longer available.", record.lastError)
    }

    @Test
    fun toScanRecord_parsesSyncStateAndModeVariants() {
        assertEquals(
            RecordSyncState.Synced,
            localEntity(syncState = "SYNCED").toScanRecord("w").syncState,
        )
        assertEquals(
            RecordSyncState.Failed,
            localEntity(syncState = "Failed").toScanRecord("w").syncState,
        )
        assertEquals(
            RecordSyncState.Pending,
            localEntity(syncState = "unknown").toScanRecord("w").syncState,
        )
        assertEquals(
            DetectionMode.Waste,
            localEntity(mode = "waste").toScanRecord("w").mode,
        )
        assertEquals(
            DetectionMode.Damage,
            localEntity(mode = "Damage").toScanRecord("w").mode,
        )
        assertNull(localEntity(mode = "other").toScanRecord("w").mode)
        assertNull(localEntity(severity = "unknown").toScanRecord("w").severity)
    }

    @Test
    fun mergeScanRecords_keepsRemoteOnlyAndAppendsLocalOnly() {
        val remote = remoteRecord(id = "remote-1", capturedAtMillis = 1_000L)
        val local = localEntity(id = "local-1", createdAtMillis = 3_000L, syncState = "pending")

        val merged = mergeScanRecords(listOf(remote), listOf(local), "worker-uid")

        assertEquals(listOf("local-1", "remote-1"), merged.map { it.id })
        val remoteResult = merged.first { it.id == "remote-1" }
        assertEquals("Remote canal", remoteResult.canalName)
        assertNull(remoteResult.photoPath)
        assertFalse(remoteResult.hasPhoto)
        assertEquals(RecordSyncState.Synced, remoteResult.syncState)
        val localResult = merged.first { it.id == "local-1" }
        assertEquals("file:///photos/local-1.jpg", localResult.photoPath)
        assertTrue(localResult.hasPhoto)
        assertEquals(RecordSyncState.Pending, localResult.syncState)
        assertEquals("worker-uid", localResult.workerId)
    }

    @Test
    fun mergeScanRecords_syncedLocalOverlaysRemotePhotoSyncAndAssessment() {
        val remote = remoteRecord(
            id = "shared",
            capturedAtMillis = 1_000L,
            severity = SeverityLevel.Severe,
            status = "REMOTE_STATUS",
            mode = DetectionMode.Damage,
            note = "remote note",
            detections = 4,
            coverage = 0.3,
            hasPhoto = false,
            photoPath = null,
            syncState = RecordSyncState.Pending,
            lastError = "old remote error",
        )
        val local = localEntity(
            id = "shared",
            createdAtMillis = 3_000L,
            photoPath = "file:///photos/shared.jpg",
            severity = "minor",
            status = "LOCAL_STATUS",
            mode = "Waste",
            note = "local note",
            detections = 1,
            coverage = 0.05,
            recommendation = "Local recommendation",
            syncState = "synced",
            lastError = null,
        )

        val merged = mergeScanRecords(listOf(remote), listOf(local), "worker-uid")

        assertEquals(1, merged.size)
        val result = merged.single()
        assertEquals("shared", result.id)
        assertEquals("file:///photos/shared.jpg", result.photoPath)
        assertTrue(result.hasPhoto)
        assertEquals(RecordSyncState.Synced, result.syncState)
        assertNull(result.lastError)
        assertEquals(SeverityLevel.Minor, result.severity)
        assertEquals("LOCAL_STATUS", result.status)
        assertEquals(DetectionMode.Waste, result.mode)
        assertEquals("local note", result.note)
        assertEquals(1, result.detections)
        assertEquals(0.05, result.coverage!!, 0.0)
        assertEquals("Local recommendation", result.recommendation)
        assertEquals("worker-uid", result.workerId)
        assertEquals(3_000L, result.capturedAtMillis)
    }

    @Test
    fun mergeScanRecords_hasPhotoIsTrueWhenEitherSourceHasPhoto() {
        val remote = remoteRecord(id = "shared", hasPhoto = true, photoPath = null)
        val local = localEntity(id = "shared", photoPath = null)

        val merged = mergeScanRecords(listOf(remote), listOf(local), "worker-uid")

        val result = merged.single()
        assertTrue(result.hasPhoto)
        assertNull(result.photoPath)
    }

    @Test
    fun mergeScanRecords_fallsBackToRemoteValuesWhenLocalBlank() {
        val remote = remoteRecord(
            id = "shared",
            canalName = "Remote canal",
            locationName = "Remote location",
            severity = SeverityLevel.Moderate,
            status = "REMOTE_STATUS",
            mode = DetectionMode.Waste,
            note = "remote note",
            detections = 5,
            coverage = 0.25,
            hasPhoto = true,
            photoPath = "remote-cache-path.jpg",
            workerId = "remote-worker",
            schemaVersion = "remote-schema",
            modelVersion = "remote-model",
            appVersion = "remote-app",
            recommendation = "Remote recommendation",
        )
        val local = localEntity(
            id = "shared",
            canalName = "   ",
            locationName = null,
            severity = null,
            status = null,
            mode = null,
            note = "   ",
            detections = null,
            coverage = null,
            photoPath = null,
            recommendation = null,
            schemaVersion = null,
            modelVersion = null,
            appVersion = null,
        )

        val merged = mergeScanRecords(listOf(remote), listOf(local), workerUid = null)

        val result = merged.single()
        assertEquals("Remote canal", result.canalName)
        assertEquals("Remote location", result.locationName)
        assertEquals(SeverityLevel.Moderate, result.severity)
        assertEquals("REMOTE_STATUS", result.status)
        assertEquals(DetectionMode.Waste, result.mode)
        assertEquals("remote note", result.note)
        assertEquals(5, result.detections)
        assertEquals(0.25, result.coverage!!, 0.0)
        assertTrue(result.hasPhoto)
        assertEquals("remote-cache-path.jpg", result.photoPath)
        assertEquals("remote-worker", result.workerId)
        assertEquals("remote-schema", result.schemaVersion)
        assertEquals("remote-model", result.modelVersion)
        assertEquals("remote-app", result.appVersion)
        assertEquals("Remote recommendation", result.recommendation)
    }

    @Test
    fun mergeScanRecords_showsPendingAndFailedLocalRecords() {
        val pending = localEntity(
            id = "pending-1",
            createdAtMillis = 2_000L,
            syncState = "pending",
            lastError = "Could not reach the server.",
        )
        val failed = localEntity(
            id = "failed-1",
            createdAtMillis = 4_000L,
            syncState = "failed",
            lastError = "This assignment is no longer available.",
        )

        val merged = mergeScanRecords(emptyList(), listOf(pending, failed), "worker-uid")

        assertEquals(listOf("failed-1", "pending-1"), merged.map { it.id })
        val failedResult = merged.first { it.id == "failed-1" }
        assertEquals(RecordSyncState.Failed, failedResult.syncState)
        assertEquals("This assignment is no longer available.", failedResult.lastError)
        val pendingResult = merged.first { it.id == "pending-1" }
        assertEquals(RecordSyncState.Pending, pendingResult.syncState)
        assertEquals("Could not reach the server.", pendingResult.lastError)
    }

    @Test
    fun mergeScanRecords_sortsNewestFirstWithIdTieBreak() {
        val remoteOld = remoteRecord(id = "remote-old", capturedAtMillis = 1_000L)
        val remoteTie = remoteRecord(id = "a-tie", capturedAtMillis = 5_000L)
        val localTie = localEntity(id = "z-tie", createdAtMillis = 5_000L)
        val localNew = localEntity(id = "local-new", createdAtMillis = 9_000L)

        val merged = mergeScanRecords(
            listOf(remoteOld, remoteTie),
            listOf(localTie, localNew),
            "worker-uid",
        )

        assertEquals(
            listOf("local-new", "z-tie", "a-tie", "remote-old"),
            merged.map { it.id },
        )
    }

    @Test
    fun mergeScanRecords_handlesEmptyInputs() {
        assertTrue(mergeScanRecords(emptyList(), emptyList(), "worker-uid").isEmpty())

        val remote = remoteRecord(id = "remote-1", capturedAtMillis = 1_000L)
        assertEquals(
            listOf("remote-1"),
            mergeScanRecords(listOf(remote), emptyList(), "worker-uid").map { it.id },
        )

        val local = localEntity(id = "local-1", createdAtMillis = 2_000L)
        assertEquals(
            listOf("local-1"),
            mergeScanRecords(emptyList(), listOf(local), "worker-uid").map { it.id },
        )
    }

    @Test
    fun toScanRecord_decodesDetectionBoxes() {
        val entity = localEntity(
            detectionBoxes = "0.1,0.2,0.3,0.4;0.5,0.6,0.9,0.95",
        )

        val record = entity.toScanRecord("worker-uid")

        assertEquals(
            listOf(
                DetectionOverlay(left = 0.1f, top = 0.2f, right = 0.3f, bottom = 0.4f),
                DetectionOverlay(left = 0.5f, top = 0.6f, right = 0.9f, bottom = 0.95f),
            ),
            record.boxes,
        )
        assertTrue(localEntity(detectionBoxes = null).toScanRecord("worker-uid").boxes.isEmpty())
        assertTrue(localEntity(detectionBoxes = "malformed").toScanRecord("worker-uid").boxes.isEmpty())
    }

    @Test
    fun mergeScanRecords_keepsLocalBoxesWhenPresent() {
        val remoteBoxes = listOf(DetectionOverlay(0.1f, 0.1f, 0.2f, 0.2f))
        val remote = remoteRecord(id = "shared", boxes = remoteBoxes)
        val local = localEntity(
            id = "shared",
            detectionBoxes = "0.3,0.4,0.5,0.6",
        )

        val result = mergeScanRecords(listOf(remote), listOf(local), "worker-uid").single()

        assertEquals(
            listOf(DetectionOverlay(left = 0.3f, top = 0.4f, right = 0.5f, bottom = 0.6f)),
            result.boxes,
        )
    }

    @Test
    fun mergeScanRecords_fallsBackToRemoteBoxesWhenLocalBoxesEmpty() {
        val remoteBoxes = listOf(DetectionOverlay(0.1f, 0.1f, 0.2f, 0.2f))
        val remote = remoteRecord(id = "shared", boxes = remoteBoxes)
        val local = localEntity(id = "shared", detectionBoxes = null)

        val result = mergeScanRecords(listOf(remote), listOf(local), "worker-uid").single()

        assertEquals(remoteBoxes, result.boxes)
    }
}
