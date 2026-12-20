package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Freezes session duration and periodization markers on the workout row; nullable with no backfill so old rows read as unknown.
val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN durationMinutes INTEGER")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN blockType TEXT")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN weekInBlock INTEGER")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN sessionStartedAt INTEGER")
    }
}