package com.example.thunder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "period_snapshots")
data class PeriodSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,           // "week" | "month"
    val periodKey: String,      // "2025-W14"  or  "2025-04"
    val physiqueXp: Int,
    val intelligenceXp: Int,
    val spiritualityXp: Int,
    val savedAt: Long = System.currentTimeMillis()
)
