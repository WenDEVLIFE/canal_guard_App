package com.wendev.canalguard.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import com.wendev.canalguard.features.records.AssignmentCacheStore
import com.wendev.canalguard.features.records.CachedAssignmentEntity
import com.wendev.canalguard.features.records.LocalScanRecordEntity
import com.wendev.canalguard.firebase.retryOnFirestorePermissionDenied
import java.util.Date
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.collections.get

data class LocationSnapshot(
    val name: String,
    val siteType: String,
    val directions: String,
    val canalId: String?,
    val canalName: String?,
    val latitude: Double?,
    val longitude: Double?,
)

data class Assignment(
    val id: String,
    val locationId: String,
    val location: LocationSnapshot,
    val work: String,
    val instructions: String,
    val priority: String,
    val dueDate: String?,
    val status: String,
)

data class AssignmentLoad(
    val assignments: List<Assignment>,
    val fromCache: Boolean,
)

data class WorkerProfile(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    val enabled: Boolean,
)

open class WorkerAccessException(message: String) : Exception(message)
class WrongRoleException : WorkerAccessException("This account is not a worker account.")
class WorkerDisabledException : WorkerAccessException("This worker account is disabled. Contact your supervisor.")

/** Rejection that retrying cannot fix (assignment gone/reassigned/cancelled/moved). */
class RecordSyncPermanentException(message: String) : Exception(message)

class AssignmentRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val assignmentCache: AssignmentCacheStore? = null,
) {
    private fun ensureWorkerAccess(tokenRole: String?, profile: DocumentSnapshot) {
        if (!profile.exists()) throw WrongRoleException()
        if (profile.getBoolean("enabled") == false) throw WorkerDisabledException()
        val profileRole = profile.getString("role")
        if (
            tokenRole == "admin" ||
            profileRole == "admin" ||
            (tokenRole != "worker" && profileRole != "worker")
        ) {
            throw WrongRoleException()
        }
    }

    suspend fun signIn(email: String, password: String) {
        val user = auth.signInWithEmailAndPassword(email, password).await().user
            ?: error("Sign-in did not return a user.")
        try {
            val tokenRole = user.getIdToken(true).await().claims["role"] as? String
            val profile = firestore.collection("users").document(user.uid).get(Source.DEFAULT).await()
            ensureWorkerAccess(tokenRole, profile)
        } catch (error: Exception) {
            runCatching { auth.signOut() }
            throw error
        }
    }

    fun hasStoredSession(): Boolean = auth.currentUser != null

    suspend fun restoreSession() {
        val user = auth.currentUser ?: return
        try {
            val tokenRole = runCatching {
                user.getIdToken(false).await().claims["role"] as? String
            }.getOrNull()
            val profile = runCatching {
                firestore.collection("users").document(user.uid).get(Source.DEFAULT).await()
            }.getOrNull()
            if (profile != null) {
                ensureWorkerAccess(tokenRole, profile)
            } else if (tokenRole != null && tokenRole != "worker") {
                throw WrongRoleException()
            }
        } catch (error: WorkerAccessException) {
            runCatching { auth.signOut() }
            throw error
        } catch (error: Exception) {
            runCatching { auth.signOut() }
            throw error
        }
    }

    suspend fun signOut(): Boolean {
        val user = auth.currentUser ?: return true
        var remoteReached = false
        try {
            withTimeoutOrNull(5_000) {
                remoteReached = runCatching { user.getIdToken(true).await() }.isSuccess
            }
        } catch (_: Exception) {
            remoteReached = false
        } finally {
            auth.signOut()
            runCatching {
                withTimeoutOrNull(5_000) { firestore.clearPersistence().await() }
            }
        }
        return remoteReached
    }

    suspend fun loadActiveAssignments(): AssignmentLoad {
        val uid = auth.currentUser?.uid ?: error("Sign in to load assignments.")
        val query = firestore.collection("investigations")
            .whereEqualTo("assignee_uid", uid)
            .whereIn("status", listOf("open", "in_progress"))

        val cache = assignmentCache
        val snapshot = try {
            retryOnFirestorePermissionDenied(auth) { query.get(Source.DEFAULT).await() }
        } catch (error: Exception) {
            // A security-rule rejection is not an offline state; surface it so the UI
            // does not claim cached assignments when the query was actually denied.
            if (error is FirebaseFirestoreException &&
                error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            ) {
                throw error
            }
            if (cache != null) {
                val assignments = sortAssignments(cache.load(uid).map { it.toAssignment() })
                return AssignmentLoad(assignments, fromCache = true)
            }
            val cachedSnapshot = query.get(Source.CACHE).await()
            return AssignmentLoad(mapAssignments(cachedSnapshot), fromCache = true)
        }

        val assignments = mapAssignments(snapshot)
        runCatching {
            cache?.replace(
                uid,
                assignments.map { it.toCacheEntity(uid, System.currentTimeMillis()) },
            )
        }
        return AssignmentLoad(assignments, fromCache = false)
    }

    private fun mapAssignments(snapshot: QuerySnapshot): List<Assignment> =
        sortAssignments(
            snapshot.documents.mapNotNull { document ->
                val locationSnapshot = document.get("location_snapshot") as? Map<*, *> ?: return@mapNotNull null
                Assignment(
                    id = document.id,
                    locationId = document.getString("location_id") ?: return@mapNotNull null,
                    location = LocationSnapshot(
                        name = locationSnapshot["name"] as? String ?: "Unnamed location",
                        siteType = locationSnapshot["site_type"] as? String ?: "waterway",
                        directions = locationSnapshot["directions"] as? String ?: "Directions unavailable.",
                        canalId = locationSnapshot["canal_id"] as? String,
                        canalName = locationSnapshot["canal_name"] as? String,
                        latitude = (locationSnapshot["latitude"] as? Number)?.toDouble(),
                        longitude = (locationSnapshot["longitude"] as? Number)?.toDouble(),
                    ),
                    work = document.getString("work") ?: "Inspection",
                    instructions = document.getString("instructions") ?: "",
                    priority = document.getString("priority") ?: "normal",
                    dueDate = (document.getTimestamp("due_date") ?: document.getTimestamp("dueDate"))?.toDate()?.toString(),
                    status = document.getString("status") ?: "open",
                )
            },
        )

    private fun sortAssignments(assignments: List<Assignment>): List<Assignment> =
        assignments.sortedWith(
            compareBy<Assignment> { priorityRank(it.priority) }
                .thenBy { it.dueDate ?: "9999-12-31" }
                .thenBy { it.id },
        )

    suspend fun loadProfile(): WorkerProfile {
        val user = auth.currentUser ?: error("Sign in to load your profile.")
        val profile = try {
            retryOnFirestorePermissionDenied(auth) {
                firestore.collection("users").document(user.uid).get(Source.DEFAULT).await()
            }
        } catch (_: Exception) {
            firestore.collection("users").document(user.uid).get(Source.CACHE).await()
        }
        val name = profile.getString("name")?.takeIf { it.isNotBlank() }
            ?: profile.getString("displayName")?.takeIf { it.isNotBlank() }
            ?: "Worker"
        val email = profile.getString("email")?.takeIf { it.isNotBlank() }
            ?: user.email
            ?: ""
        val role = profile.getString("role")?.takeIf { it.isNotBlank() } ?: "worker"
        val enabled = profile.getBoolean("enabled") ?: true
        return WorkerProfile(
            uid = user.uid,
            name = name,
            email = email,
            role = role,
            enabled = enabled,
        )
    }

    suspend fun changePassword(currentPassword: String, newPassword: String) {
        val user = auth.currentUser ?: error("Sign in to change your password.")
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: error("This account has no email address.")
        user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
        user.updatePassword(newPassword).await()
    }

    private fun priorityRank(priority: String): Int = when (priority) {
        "urgent" -> 0
        "high" -> 1
        "normal" -> 2
        "low" -> 3
        else -> 4
    }

    suspend fun saveInvestigation(
        assignment: Assignment,
        inspectionId: String,
        note: String,
    ) {
        val uid = auth.currentUser?.uid ?: error("Sign in before saving an investigation.")
        retryOnFirestorePermissionDenied(auth) {
            saveInvestigationInternal(assignment, inspectionId, note, uid)
        }
    }

    private suspend fun saveInvestigationInternal(
        assignment: Assignment,
        inspectionId: String,
        note: String,
        uid: String,
    ) {
        val task = firestore.collection("investigations").document(assignment.id)
        task.set(
            mapOf("status" to "in_progress", "worker_started_at" to Timestamp.now()),
            SetOptions.merge(),
        ).await()
        val inspection = firestore.collection("inspections").document(inspectionId)
        val existing = try {
            inspection.get(Source.DEFAULT).await()
        } catch (_: Exception) {
            inspection.get(Source.CACHE).await()
        }
        val submittedAt = Timestamp.now()
        if (!existing.exists()) {
            val inspectionFields = mutableMapOf<String, Any?>(
                "worker_id" to uid,
                "investigation_id" to assignment.id,
                "location_id" to assignment.locationId,
                "captured_at" to submittedAt,
                "worker_note" to note.trim().ifBlank { null },
                // The inspection doc only exists in Firestore once uploaded.
                "sync_state" to "synced",
            )
            assignment.location.canalId
                ?.takeIf { it.isNotBlank() }
                ?.let { inspectionFields["canal_id"] = it }
            assignment.location.canalName
                ?.takeIf { it.isNotBlank() }
                ?.let { inspectionFields["canal_name"] = it }
            assignment.location.name
                .takeIf { it.isNotBlank() }
                ?.let { inspectionFields["location_name"] = it }
            firestore.runBatch { batch ->
                batch.set(inspection, inspectionFields)
                batch.update(task, mapOf(
                    "status" to "submitted",
                    "last_inspection_id" to inspectionId,
                    "worker_submitted_at" to submittedAt,
                ))
            }.await()
        } else {
            task.update(mapOf(
                "status" to "submitted",
                "last_inspection_id" to inspectionId,
                "worker_submitted_at" to submittedAt,
            )).await()
        }
    }

    /**
     * Uploads a locally queued scan record. Idempotent: if the inspection already exists
     * in Firestore it returns without overwriting it. Does not touch Room; the worker owns
     * local sync-state updates.
     */
    suspend fun syncLocalRecord(record: LocalScanRecordEntity) {
        val uid = auth.currentUser?.uid ?: error("Sign in before syncing records.")
        try {
            retryOnFirestorePermissionDenied(auth) {
                syncLocalRecordInternal(record, uid)
            }
        } catch (error: FirebaseFirestoreException) {
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                throw RecordSyncPermanentException("This assignment is no longer available.")
            }
            throw error
        }
    }

    private suspend fun syncLocalRecordInternal(
        record: LocalScanRecordEntity,
        uid: String,
    ) {
        val inspectionRef = firestore.collection("inspections").document(record.id)
        val existing = try {
            inspectionRef.get(Source.DEFAULT).await()
        } catch (error: FirebaseFirestoreException) {
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw error
        }
        if (existing?.exists() == true) return

        val taskRef = firestore.collection("investigations").document(record.assignmentId)
        val task = taskRef.get(Source.DEFAULT).await()
        if (!task.exists()) {
            throw RecordSyncPermanentException("This assignment is no longer available.")
        }
        val assignee = task.getString("assignee_uid")
        if (assignee != null && assignee != uid) {
            throw RecordSyncPermanentException("This assignment is no longer available.")
        }
        val status = task.getString("status")
        if (!isSyncableTaskStatus(status)) {
            throw RecordSyncPermanentException("This assignment is no longer available.")
        }
        if (task.getString("location_id") != record.locationId) {
            throw RecordSyncPermanentException("This assignment location has changed.")
        }
        if (status == "open") {
            taskRef.update(
                mapOf(
                    "status" to "in_progress",
                    "worker_started_at" to Timestamp.now(),
                ),
            ).await()
        }

        val submittedAt = Timestamp.now()
        val fields = buildInspectionFields(record, uid)

        firestore.runBatch { batch ->
            batch.set(inspectionRef, fields)
            batch.update(
                taskRef,
                mapOf(
                    "status" to "submitted",
                    "last_inspection_id" to record.id,
                    "worker_submitted_at" to submittedAt,
                ),
            )
        }.await()
    }
}

/**
 * Task statuses that can still accept an inspection. `submitted` stays accepted so a
 * worker can add repeated scans to the same assignment; each upload refreshes the task's
 * `last_inspection_id` / `worker_submitted_at` while keeping it submitted.
 */
internal fun isSyncableTaskStatus(status: String?): Boolean =
    status == "open" || status == "in_progress" || status == "submitted"

/**
 * Builds the Firestore `inspections/{id}` payload for a locally saved scan record.
 * Photo paths/URIs/bytes and raw detection boxes are intentionally never included;
 * only the `has_photo` boolean leaves the device.
 */
internal fun buildInspectionFields(
    record: LocalScanRecordEntity,
    uid: String,
): Map<String, Any?> {
    val fields = mutableMapOf<String, Any?>(
        "worker_id" to uid,
        "investigation_id" to record.assignmentId,
        "location_id" to record.locationId,
        "captured_at" to Timestamp(Date(record.createdAtMillis)),
        "worker_note" to record.note.trim().ifBlank { null },
        // The inspection doc only exists in Firestore once uploaded.
        "sync_state" to "synced",
        "has_photo" to (record.photoPath != null),
    )
    record.canalId?.takeIf { it.isNotBlank() }?.let { fields["canal_id"] = it }
    record.canalName?.takeIf { it.isNotBlank() }?.let { fields["canal_name"] = it }
    record.locationName?.takeIf { it.isNotBlank() }?.let { fields["location_name"] = it }

    val assessment = mutableMapOf<String, Any?>()
    record.severity?.takeIf { it.isNotBlank() }?.let { assessment["severity"] = it.lowercase() }
    record.status?.takeIf { it.isNotBlank() }?.let { assessment["status"] = it }
    record.recommendation?.takeIf { it.isNotBlank() }?.let { assessment["recommendation"] = it }
    record.detections?.let { assessment["detections"] = it }
    record.coverage?.let { assessment["coverage_ratio"] = it }
    if (assessment.isNotEmpty()) fields["assessment"] = assessment

    record.mode?.takeIf { it.isNotBlank() }?.let { fields["mode"] = it.lowercase() }
    record.schemaVersion?.takeIf { it.isNotBlank() }?.let { fields["schema_version"] = it }
    record.modelVersion?.takeIf { it.isNotBlank() }?.let { fields["model_version"] = it }
    record.appVersion?.takeIf { it.isNotBlank() }?.let { fields["app_version"] = it }
    record.feedbackScore?.let { fields["feedback_score"] = it }
    record.feedbackComment?.takeIf { it.isNotBlank() }?.let { fields["feedback_comment"] = it }
    return fields
}

fun Assignment.toCacheEntity(workerUid: String, cachedAtMillis: Long): CachedAssignmentEntity =
    CachedAssignmentEntity(
        id = id,
        workerUid = workerUid,
        locationId = locationId,
        locationName = location.name,
        siteType = location.siteType,
        directions = location.directions,
        canalId = location.canalId,
        canalName = location.canalName,
        latitude = location.latitude,
        longitude = location.longitude,
        work = work,
        instructions = instructions,
        priority = priority,
        dueDate = dueDate,
        status = status,
        cachedAtMillis = cachedAtMillis,
    )

fun CachedAssignmentEntity.toAssignment(): Assignment =
    Assignment(
        id = id,
        locationId = locationId,
        location = LocationSnapshot(
            name = locationName,
            siteType = siteType,
            directions = directions,
            canalId = canalId,
            canalName = canalName,
            latitude = latitude,
            longitude = longitude,
        ),
        work = work,
        instructions = instructions,
        priority = priority,
        dueDate = dueDate,
        status = status,
    )
