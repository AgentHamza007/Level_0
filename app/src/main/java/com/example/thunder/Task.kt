package com.example.thunder
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val genre: String, // Physique, Spirituality, or Intelligence
    val plannedTime: String, // The tentative timestamp
    val createdTimestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val isExpired: Boolean = false // Moves to Tab 3 if true
)