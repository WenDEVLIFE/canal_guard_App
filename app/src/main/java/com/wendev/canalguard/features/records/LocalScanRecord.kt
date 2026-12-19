package com.wendev.canalguard.features.records

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wendev.canalguard.features.sync.RecordSyncWorker

/**
 * Offline-first record of a captured scan. Saved to Room before any remote
 * sync is attempted; [syncState] stays "pending" until a future SyncWorker
 * confirms server acceptance.
 */
@Entity(tableName = "scan_records")
data class LocalScanRecordEntity(
    @PrimaryKey val id: String,
    val assignmentId: String,
    val locationId: String,
    val canalId: String?,
    val canalName: String?,
    val locationName: String?,
    val photoPath: String?,
    val verdict: String,
    val severity: String?,
    val status: String?,
    val mode: String?,
    val detections: Int?,
    val coverage: Double?,
    val recommendation: String?,
    val action: String?,
    val note: String,
    val feedbackScore: Int?,
    val feedbackComment: String?,
    val schemaVersion: String?,
    val modelVersion: String?,
    val appVersion: String?,
    val createdAtMillis: Long,
    val syncState: String = "pending",
    val lastError: String? = null,
    val detectionBoxes: String? = null,
)

@Dao
interface LocalScanRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalScanRecordEntity)

    @Query("SELECT * FROM scan_records ORDER BY createdAtMillis DESC")
    suspend fun getAll(): List<LocalScanRecordEntity>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LocalScanRecordEntity?

    @Query("SELECT * FROM scan_records WHERE syncState = 'pending' ORDER BY createdAtMillis ASC LIMIT :limit")
    suspend fun getPending(limit: Int): List<LocalScanRecordEntity>

    @Query("SELECT COUNT(*) FROM scan_records WHERE syncState = 'pending'")
    suspend fun countPending(): Int

    @Query("UPDATE scan_records SET syncState = :state, lastError = :lastError WHERE id = :id")
    suspend fun updateSyncState(id: String, state: String, lastError: String?)

    @Query("UPDATE scan_records SET syncState = 'pending', lastError = NULL WHERE syncState = 'failed'")
    suspend fun requeueFailed()

    @Query("UPDATE scan_records SET photoPath = NULL WHERE id = :id")
    suspend fun clearPhotoPath(id: String)
}

/**
 * Offline cache of a worker's active assignment, keyed by [id] (investigation
 * document id) and scoped by [workerUid]. Mirrors [Assignment] and its
 * [LocationSnapshot] so an offline load can rebuild the same list as Firestore.
 */
@Entity(tableName = "cached_assignments")
data class CachedAssignmentEntity(
    @PrimaryKey val id: String,
    val workerUid: String,
    val locationId: String,
    val locationName: String,
    val siteType: String,
    val directions: String,
    val canalId: String?,
    val canalName: String?,
    val latitude: Double?,
    val longitude: Double?,
    val work: String,
    val instructions: String,
    val priority: String,
    val dueDate: String?,
    val status: String,
    val cachedAtMillis: Long,
)

@Dao
interface CachedAssignmentDao {
    @Query("SELECT * FROM cached_assignments WHERE workerUid = :workerUid")
    suspend fun getAll(workerUid: String): List<CachedAssignmentEntity>

    @Query("DELETE FROM cached_assignments WHERE workerUid = :workerUid")
    suspend fun clear(workerUid: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedAssignmentEntity>)
}

@Database(
    entities = [LocalScanRecordEntity::class, CachedAssignmentEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class CanalGuardDatabase : RoomDatabase() {
    abstract fun localScanRecordDao(): LocalScanRecordDao
    abstract fun cachedAssignmentDao(): CachedAssignmentDao

    companion object {
        private const val DATABASE_NAME = "canalguard.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_assignments` (
                        `id` TEXT NOT NULL,
                        `workerUid` TEXT NOT NULL,
                        `locationId` TEXT NOT NULL,
                        `locationName` TEXT NOT NULL,
                        `siteType` TEXT NOT NULL,
                        `directions` TEXT NOT NULL,
                        `canalId` TEXT,
                        `canalName` TEXT,
                        `latitude` REAL,
                        `longitude` REAL,
                        `work` TEXT NOT NULL,
                        `instructions` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `dueDate` TEXT,
                        `status` TEXT NOT NULL,
                        `cachedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `scan_records` ADD COLUMN `detectionBoxes` TEXT",
                )
            }
        }

        @Volatile
        private var instance: CanalGuardDatabase? = null

        fun getInstance(context: Context): CanalGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CanalGuardDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

/** Thin wrapper around [CanalGuardDatabase] for saving and reading local scan records. */
class LocalRecordStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val dao: LocalScanRecordDao =
        CanalGuardDatabase.getInstance(appContext).localScanRecordDao()

    suspend fun save(record: LocalScanRecordEntity) {
        dao.upsert(record)
    }

    suspend fun records(): List<LocalScanRecordEntity> = dao.getAll()

    suspend fun record(id: String): LocalScanRecordEntity? = dao.getById(id)

    suspend fun pendingRecords(limit: Int): List<LocalScanRecordEntity> = dao.getPending(limit)

    suspend fun pendingCount(): Int = dao.countPending()

    suspend fun updateSyncState(id: String, state: String, lastError: String?) {
        dao.updateSyncState(id, state, lastError)
    }

    /** Moves previously `failed` rows back to `pending` so the next sync run retries them. */
    suspend fun requeueFailed() {
        dao.requeueFailed()
    }

    /**
     * Clears only the local photo URI for [id]; the record row and all other fields
     * (sync state, feedback, assessment, note) stay intact.
     */
    suspend fun clearPhotoPath(id: String) {
        dao.clearPhotoPath(id)
    }

    /** Schedules the background queue that drains pending local records when network is available. */
    fun requestSync() {
        RecordSyncWorker.enqueue(appContext)
    }
}
