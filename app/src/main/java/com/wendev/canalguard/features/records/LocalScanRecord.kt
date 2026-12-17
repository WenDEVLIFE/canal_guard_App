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
)

@Dao
interface LocalScanRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalScanRecordEntity)

    @Query("SELECT * FROM scan_records ORDER BY createdAtMillis DESC")
    suspend fun getAll(): List<LocalScanRecordEntity>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LocalScanRecordEntity?

    @Query("UPDATE scan_records SET syncState = :state, lastError = :lastError WHERE id = :id")
    suspend fun updateSyncState(id: String, state: String, lastError: String?)
}

@Database(entities = [LocalScanRecordEntity::class], version = 1, exportSchema = false)
abstract class CanalGuardDatabase : RoomDatabase() {
    abstract fun localScanRecordDao(): LocalScanRecordDao

    companion object {
        private const val DATABASE_NAME = "canalguard.db"

        @Volatile
        private var instance: CanalGuardDatabase? = null

        fun getInstance(context: Context): CanalGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CanalGuardDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }
    }
}

/** Thin wrapper around [CanalGuardDatabase] for saving and reading local scan records. */
class LocalRecordStore(context: Context) {
    private val dao: LocalScanRecordDao =
        CanalGuardDatabase.getInstance(context.applicationContext).localScanRecordDao()

    suspend fun save(record: LocalScanRecordEntity) {
        dao.upsert(record)
    }

    suspend fun records(): List<LocalScanRecordEntity> = dao.getAll()

    suspend fun record(id: String): LocalScanRecordEntity? = dao.getById(id)

    suspend fun updateSyncState(id: String, state: String, lastError: String?) {
        dao.updateSyncState(id, state, lastError)
    }
}
