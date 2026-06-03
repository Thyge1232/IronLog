package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Fortryd 27 -> 28
        db.execSQL("ALTER TABLE program_templates DROP COLUMN volumeProfile")
        db.execSQL("ALTER TABLE workout_day_templates DROP COLUMN volumeProfile")
        db.execSQL("ALTER TABLE exercise_slots DROP COLUMN tier")

        // Fortryd 26 -> 27
        db.execSQL("ALTER TABLE exercises DROP COLUMN tier")
        db.execSQL("ALTER TABLE planned_exercises DROP COLUMN is_auto_prescribed")
    }
}
