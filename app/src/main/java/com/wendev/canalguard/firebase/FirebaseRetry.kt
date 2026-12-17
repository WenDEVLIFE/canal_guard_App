package com.wendev.canalguard.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

/**
 * Runs [block] and, when Firestore rejects it with PERMISSION_DENIED, force-refreshes
 * the current user's ID token and retries exactly once. This recovers from an expired
 * token while keeping offline failures intact: if the refresh itself fails, the original
 * error is rethrown so callers can fall back to Room/cached data.
 */
suspend fun <T> retryOnFirestorePermissionDenied(
    auth: FirebaseAuth,
    block: suspend () -> T,
): T {
    try {
        return block()
    } catch (error: FirebaseFirestoreException) {
        if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
        val user = auth.currentUser ?: throw error
        try {
            user.getIdToken(true).await()
        } catch (_: Exception) {
            throw error
        }
        return block()
    }
}
