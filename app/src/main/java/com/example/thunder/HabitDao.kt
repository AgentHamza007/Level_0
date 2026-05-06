package com.example.thunder

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY category, title")
    fun getActiveHabits(): Flow<List<Habit>>

    @Insert
    suspend fun insertHabit(habit: Habit)

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Query("SELECT * FROM habit_log WHERE dateStamp LIKE :monthPrefix || '%'")
    fun getLogsForMonth(monthPrefix: String): Flow<List<HabitLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLog)

    @Query("SELECT * FROM habit_log WHERE habitId = :habitId AND dateStamp = :dateStamp LIMIT 1")
    suspend fun getLog(habitId: Int, dateStamp: String): HabitLog?

    @Query("SELECT * FROM habit_log WHERE isChecked = 1 AND dateStamp >= :since")
    fun getCheckedLogsSince(since: String): Flow<List<HabitLog>>

    // All-time XP grouped by category
    @Query("""
        SELECT habits.category AS category, COALESCE(SUM(habit_log.xpEarned), 0) AS totalXp
        FROM habits
        LEFT JOIN habit_log ON habit_log.habitId = habits.id AND habit_log.isChecked = 1
        WHERE habits.isActive = 1
        GROUP BY habits.category
    """)
    fun getXpGroupedByCategory(): Flow<List<CategoryXpResult>>

    // XP grouped by category within a date range
    @Query("""
        SELECT habits.category AS category, COALESCE(SUM(habit_log.xpEarned), 0) AS totalXp
        FROM habits
        LEFT JOIN habit_log ON habit_log.habitId = habits.id
            AND habit_log.isChecked = 1
            AND habit_log.dateStamp BETWEEN :from AND :to
        WHERE habits.isActive = 1
        GROUP BY habits.category
    """)
    fun getXpGroupedByCategoryBetween(from: String, to: String): Flow<List<CategoryXpResult>>
}
