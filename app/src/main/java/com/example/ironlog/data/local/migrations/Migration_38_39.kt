package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Adds nullable planned_workouts.bodyweightKg: NULL means the lifter did not weigh in, unlike a 0.0 default that would fake it.
val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `planned_workouts` ADD COLUMN `bodyweightKg` REAL")
    }
}
