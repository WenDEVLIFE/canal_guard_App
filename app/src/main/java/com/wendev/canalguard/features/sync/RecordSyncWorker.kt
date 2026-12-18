package com.wendev.canalguard.features.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.wendev.canalguard.di.AppContainer
import com.wendev.canalguard.repository.RecordSyncPermanentException
import java.util.concurrent.TimeUnit

/**
 * Drains the local pending `scan_records` queue in batches of [BATCH_SIZE] whenever the
 * device has network connectivity. Previously `failed` rows are requeued once at the start
 * of each worker run so they are retried; transient failures return [Result.retry] so
 * WorkManager backs off and retries, while permanently rejected records are marked `failed`
 * with their error while the rest of the queue continues.
 */
class RecordSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = AppContainer(applicationContext)
        if (!container.configured) return Result.failure()
        val assignmentRepository = container.assignmentRepository ?: return Result.failure()
        val user = FirebaseAuth.getInstance().currentUser ?: return Result.success()
        if (user.uid.isBlank()) return Result.success()
        val recordRepository = container.recordRepository

        try {
            recordRepository.requeueFailed()
        } catch (_: Exception) {
            return Result.retry()
        }

        while (true) {
            val batch = try {
                recordRepository.pendingRecords(BATCH_SIZE)
            } catch (_: Exception) {
                return Result.retry()
            }
            if (batch.isEmpty()) break

            for (record in batch) {
                if (isStopped) return Result.retry()
                try {
                    assignmentRepository.syncLocalRecord(record)
                } catch (error: RecordSyncPermanentException) {
                    runCatching { recordRepository.updateSyncState(record.id, "failed", error.message) }
                    continue
                } catch (error: Exception) {
                    runCatching {
                        recordRepository.updateSyncState(
                            record.id,
                            "pending",
                            error.message?.takeIf { it.isNotBlank() } ?: "Could not reach the server.",
                        )
                    }
                    return Result.retry()
                }

                try {
                    recordRepository.updateSyncState(record.id, "synced", null)
                } catch (error: Exception) {
                    runCatching {
                        recordRepository.updateSyncState(
                            record.id,
                            "pending",
                            error.message?.takeIf { it.isNotBlank() } ?: "Could not save sync state.",
                        )
                    }
                    return Result.retry()
                }
            }
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "canalguard_record_sync"
        const val BATCH_SIZE = 10

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<RecordSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request,
                )
        }
    }
}
