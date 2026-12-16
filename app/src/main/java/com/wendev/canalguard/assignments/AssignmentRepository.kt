package com.wendev.canalguard.assignments

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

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

class WrongRoleException : Exception("This account is not a worker account.")

class AssignmentRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    suspend fun signIn(email: String, password: String) {
        val user = auth.signInWithEmailAndPassword(email, password).await().user
            ?: error("Sign-in did not return a user.")
        val role = user.getIdToken(true).await().claims["role"] as? String
            ?: firestore.collection("users").document(user.uid).get().await().getString("role")
        if (role != "worker") {
            auth.signOut()
            throw WrongRoleException()
        }
    }

    fun hasStoredSession(): Boolean = auth.currentUser != null

    suspend fun restoreSession() {
        val user = auth.currentUser ?: return
        val role = try {
            user.getIdToken(false).await().claims["role"] as? String
                ?: firestore.collection("users").document(user.uid).get(Source.DEFAULT).await().getString("role")
        } catch (_: Exception) {
            null
        }
        if (role != null && role != "worker") {
            auth.signOut()
            throw WrongRoleException()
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

        val (snapshot, fromCache) = try {
            query.get(Source.DEFAULT).await() to false
        } catch (error: Exception) {
            query.get(Source.CACHE).await() to true
        }

        val assignments = snapshot
            .documents
            .mapNotNull { document ->
                val snapshot = document.get("location_snapshot") as? Map<*, *> ?: return@mapNotNull null
                Assignment(
                    id = document.id,
                    locationId = document.getString("location_id") ?: return@mapNotNull null,
                    location = LocationSnapshot(
                        name = snapshot["name"] as? String ?: "Unnamed location",
                        siteType = snapshot["site_type"] as? String ?: "waterway",
                        directions = snapshot["directions"] as? String ?: "Directions unavailable.",
                        canalId = snapshot["canal_id"] as? String,
                        canalName = snapshot["canal_name"] as? String,
                        latitude = (snapshot["latitude"] as? Number)?.toDouble(),
                        longitude = (snapshot["longitude"] as? Number)?.toDouble(),
                    ),
                    work = document.getString("work") ?: "Inspection",
                    instructions = document.getString("instructions") ?: "",
                    priority = document.getString("priority") ?: "normal",
                    dueDate = (document.getTimestamp("due_date") ?: document.getTimestamp("dueDate"))?.toDate()?.toString(),
                    status = document.getString("status") ?: "open",
                )
            }
            .sortedWith(
                compareBy<Assignment> { priorityRank(it.priority) }
                    .thenBy { it.dueDate ?: "9999-12-31" }
                    .thenBy { it.id },
            )
        return AssignmentLoad(assignments, fromCache)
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
            firestore.runBatch { batch ->
                batch.set(inspection, mapOf(
                    "worker_id" to uid,
                    "investigation_id" to assignment.id,
                    "location_id" to assignment.locationId,
                    "captured_at" to submittedAt,
                    "worker_note" to note.trim().ifBlank { null },
                    "sync_state" to "pending",
                ))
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
}
