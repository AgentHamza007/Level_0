package com.example.thunder

/** Returned by the daily-check-count query — one row per day that has ≥1 check. */
data class DailyCount(
    val dateStamp: String,  // "yyyy-MM-dd"
    val count: Int
)
