package com.example.thunder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,   // "Physique" | "Intelligence" | "Spirituality"
    val xpWeight: Int = 1,  // 1–5 XP per check
    val isActive: Boolean = true
)
