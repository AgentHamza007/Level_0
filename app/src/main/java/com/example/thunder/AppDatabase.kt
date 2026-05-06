package com.example.thunder

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Task::class, Habit::class, HabitLog::class, PeriodSnapshot::class, Category::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun periodSnapshotDao(): PeriodSnapshotDao
    abstract fun categoryDao(): CategoryDao
}

private fun SupportSQLiteDatabase.createHabits() {
    execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, xpWeight INTEGER NOT NULL DEFAULT 1, isActive INTEGER NOT NULL DEFAULT 1)")
    execSQL("CREATE TABLE IF NOT EXISTS habit_log (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, habitId INTEGER NOT NULL, dateStamp TEXT NOT NULL, isChecked INTEGER NOT NULL DEFAULT 0, xpEarned INTEGER NOT NULL DEFAULT 0, FOREIGN KEY (habitId) REFERENCES habits(id) ON DELETE CASCADE)")
    execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_log_habitId_dateStamp ON habit_log (habitId, dateStamp)")
}

private fun SupportSQLiteDatabase.createSnapshots() {
    execSQL("CREATE TABLE IF NOT EXISTS period_snapshots (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, periodKey TEXT NOT NULL, physiqueXp INTEGER NOT NULL DEFAULT 0, intelligenceXp INTEGER NOT NULL DEFAULT 0, spiritualityXp INTEGER NOT NULL DEFAULT 0, savedAt INTEGER NOT NULL DEFAULT 0)")
}

private fun SupportSQLiteDatabase.createCategories() {
    execSQL("CREATE TABLE IF NOT EXISTS categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex TEXT NOT NULL)")
    execSQL("INSERT OR IGNORE INTO categories (name, colorHex) VALUES ('Physique', '#00BFFF')")
    execSQL("INSERT OR IGNORE INTO categories (name, colorHex) VALUES ('Intelligence', '#39FF14')")
    execSQL("INSERT OR IGNORE INTO categories (name, colorHex) VALUES ('Spirituality', '#BC13FE')")
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createHabits() }
}
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createSnapshots() }
}
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createCategories() }
}
val MIGRATION_1_3 = object : Migration(1, 3) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createHabits(); db.createSnapshots() }
}
val MIGRATION_1_4 = object : Migration(1, 4) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createHabits(); db.createSnapshots(); db.createCategories() }
}
val MIGRATION_2_4 = object : Migration(2, 4) {
    override fun migrate(db: SupportSQLiteDatabase) { db.createSnapshots(); db.createCategories() }
}
