package com.example.thunder

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodSnapshotDao {

    @Query("SELECT * FROM period_snapshots ORDER BY savedAt DESC")
    fun getAllSnapshots(): Flow<List<PeriodSnapshot>>

    @Query("SELECT * FROM period_snapshots WHERE type = :type ORDER BY savedAt DESC")
    fun getSnapshotsByType(type: String): Flow<List<PeriodSnapshot>>

    // Get the snapshot just before a given period key (for delta comparison)
    @Query("""
        SELECT * FROM period_snapshots 
        WHERE type = :type AND periodKey < :currentKey 
        ORDER BY periodKey DESC 
        LIMIT 1
    """)
    suspend fun getPreviousSnapshot(type: String, currentKey: String): PeriodSnapshot?

    @Query("SELECT * FROM period_snapshots WHERE type = :type AND periodKey = :key LIMIT 1")
    suspend fun getSnapshot(type: String, key: String): PeriodSnapshot?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: PeriodSnapshot)

    @Delete
    suspend fun deleteSnapshot(snapshot: PeriodSnapshot)
}
