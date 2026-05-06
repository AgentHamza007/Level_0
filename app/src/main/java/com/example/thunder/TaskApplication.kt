package com.example.thunder

import android.app.Application
import androidx.room.Room

class TaskApplication : Application() {
    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "task_database")
            .addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                MIGRATION_1_3, MIGRATION_1_4, MIGRATION_2_4
            )
            .build()
    }
}
