package com.wendev.canalguard.ui.previews

import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.LocationSnapshot
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.features.records.RecordSyncState
import com.wendev.canalguard.features.records.ScanRecord
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import java.time.LocalDate
import java.time.ZoneId

internal fun previewAssignment(
    id: String = "inv-001",
    canalName: String = "Barangay 1 Canal",
    priority: String = "urgent",
    status: String = "open",
): Assignment = Assignment(
    id = id,
    locationId = "loc-001",
    location = LocationSnapshot(
        name = "Barangay 1 Canal Outfall",
        siteType = "canal outfall",
        directions = "From the barangay hall, walk 120 m north along the concrete footpath; the outfall is behind the covered court.",
        canalId = "canal-001",
        canalName = canalName,
        latitude = 14.5995,
        longitude = 120.9842,
    ),
    work = "Inspect the outfall for damage and photograph any blockages.",
    instructions = "Capture the full outfall and at least two close-ups of structural damage. Do not enter the waterway.",
    priority = priority,
    dueDate = "2026-12-18T09:00:00Z",
    status = status,
)

internal fun previewAssignments(): List<Assignment> = listOf(
    previewAssignment(),
    previewAssignment(
        id = "inv-002",
        canalName = "Poblacion Main Canal",
        priority = "normal",
        status = "in_progress",
    ).copy(
        locationId = "loc-002",
        location = LocationSnapshot(
            name = "Poblacion Main Canal Bridge",
            siteType = "canal bridge",
            directions = "Take the east gate of the public market and follow the canal service road for 80 m.",
            canalId = "canal-002",
            canalName = "Poblacion Main Canal",
            latitude = 14.6012,
            longitude = 120.9821,
        ),
        work = "Record waste accumulation under the bridge and note the nearest collection point.",
        instructions = "Keep a safe distance from the edge and include a wide shot of the bridge.",
        priority = "normal",
        dueDate = "2026-12-21T13:30:00Z",
        status = "in_progress",
    ),
)

internal fun previewWorkerProfile(
    name: String = "Nele Litoriya",
    email: String = "worker@canalguard.app",
    role: String = "worker",
    enabled: Boolean = true,
    uid: String = "worker-001",
): WorkerProfile = WorkerProfile(
    uid = uid,
    name = name,
    email = email,
    role = role,
    enabled = enabled,
)

private fun previewEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
    LocalDate.of(year, month, day)
        .atTime(hour, minute)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

internal fun previewScanRecord(
    id: String = "insp-001",
    canalId: String = "canal-001",
    canalName: String = "Barangay 1 Canal Outfall",
    locationId: String = "loc-001",
    locationName: String = "Barangay 1 Canal Outfall",
    capturedAtMillis: Long? = previewEpochMillis(2026, 12, 17, 9, 0),
    severity: SeverityLevel? = SeverityLevel.Moderate,
    status: String? = null,
    mode: DetectionMode? = DetectionMode.Damage,
    note: String = "Visible crack along the lower wall near the outfall. Reported to the barangay supervisor.",
    detections: Int? = 3,
    coverage: Double? = 0.124,
    hasPhoto: Boolean = false,
    photoPath: String? = null,
    workerId: String? = "worker-001",
    schemaVersion: String? = "1.0",
    modelVersion: String? = "damage-int8-v1",
    appVersion: String? = "1.0",
    recommendation: String? = "Professional structural inspection advised.",
    syncState: RecordSyncState = RecordSyncState.Pending,
    lastError: String? = null,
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
)

internal fun previewScanRecords(): List<ScanRecord> = listOf(
    previewScanRecord(
        id = "insp-003",
        canalId = "canal-002",
        canalName = "Poblacion Main Canal Bridge",
        locationId = "loc-002",
        locationName = "Poblacion Main Canal Bridge",
        capturedAtMillis = previewEpochMillis(2026, 12, 17, 14, 20),
        severity = SeverityLevel.Severe,
        mode = DetectionMode.Damage,
        note = "Large spall under the bridge deck edge. Area cordoned off from the footpath.",
        detections = 5,
        coverage = 0.248,
        recommendation = "Professional structural inspection advised.",
        syncState = RecordSyncState.Pending,
    ),
    previewScanRecord(
        id = "insp-002",
        canalId = "canal-003",
        canalName = "Mabini Drainage Channel",
        locationId = "loc-003",
        locationName = "Mabini Drainage Channel",
        capturedAtMillis = previewEpochMillis(2026, 12, 17, 9, 5),
        severity = SeverityLevel.Inconclusive,
        status = "NO_WASTE_DETECTED",
        mode = DetectionMode.Waste,
        note = "",
        detections = 0,
        coverage = 0.0,
        modelVersion = "waste-int8-v1",
        recommendation = "No waste detected in this photo. Continue routine monitoring.",
        syncState = RecordSyncState.Synced,
    ),
    previewScanRecord(
        id = "insp-001",
        canalId = "canal-001",
        canalName = "Barangay 1 Canal Outfall",
        locationId = "loc-001",
        locationName = "Barangay 1 Canal Outfall",
        capturedAtMillis = previewEpochMillis(2026, 12, 15, 16, 45),
        severity = SeverityLevel.Minor,
        mode = DetectionMode.Damage,
        note = "Hairline crack on the outfall wall. Photo was captured offline.",
        detections = 2,
        coverage = 0.061,
        recommendation = "Professional structural inspection advised.",
        syncState = RecordSyncState.Failed,
        lastError = "This canal is not on your list. Your supervisor can add it.",
    ),
)
