package com.wendev.canalguard.ui.previews

import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.LocationSnapshot
import com.wendev.canalguard.assignments.WorkerProfile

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
