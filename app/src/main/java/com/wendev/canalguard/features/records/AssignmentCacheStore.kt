package com.wendev.canalguard.features.records

import android.content.Context
import androidx.room.withTransaction

/**
 * Thin wrapper around [CanalGuardDatabase] for the offline active-assignment
 * cache. Rows are scoped by the signed-in worker's Firebase UID.
 */
class AssignmentCacheStore(context: Context) {
    private val database = CanalGuardDatabase.getInstance(context.applicationContext)

    suspend fun load(workerUid: String): List<CachedAssignmentEntity> =
        database.cachedAssignmentDao().getAll(workerUid)

    suspend fun replace(workerUid: String, items: List<CachedAssignmentEntity>) {
        database.withTransaction {
            val dao = database.cachedAssignmentDao()
            dao.clear(workerUid)
            if (items.isNotEmpty()) dao.insertAll(items)
        }
    }

    suspend fun clear(workerUid: String) {
        database.cachedAssignmentDao().clear(workerUid)
    }
}
