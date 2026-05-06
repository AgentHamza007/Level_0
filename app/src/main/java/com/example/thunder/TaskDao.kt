package com.example.thunder
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND isExpired = 0")
    fun getTodayTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE createdTimestamp BETWEEN :startTime AND :endTime")
    fun getTasksByRange(startTime: Long, endTime: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE isCompleted = 1")
    fun getFinishedTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE isExpired = 1")
    fun getUnfinishedTasks(): Flow<List<Task>>

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun clearFinishedTasks()

    @Insert
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("""
    UPDATE tasks 
    SET isExpired = true 
    WHERE isCompleted = false 
    AND isExpired = false 
    AND createdTimestamp < :startOfToday
""")
    suspend fun markOldTasksAsExpired(startOfToday: Long)
}