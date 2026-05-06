package com.example.thunder

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_log",
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE   // deleting a habit wipes its logs
        )
    ],
    indices = [Index(value = ["habitId", "dateStamp"], unique = true)]
)
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val habitId: Int,
    val dateStamp: String,   // "yyyy-MM-dd"  e.g. "2025-04-15"
    val isChecked: Boolean = false,
    val xpEarned: Int = 0
)
