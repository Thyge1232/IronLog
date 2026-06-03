package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Global program volume profile (LOW, MEDIUM, HIGH)
        db.execSQL("ALTER TABLE program_templates ADD COLUMN volumeProfile TEXT NOT NULL DEFAULT 'MEDIUM'")

        // 2. Day-specific volume profile override (Allows heavy/light days)
        db.execSQL("ALTER TABLE workout_day_templates ADD COLUMN volumeProfile TEXT NOT NULL DEFAULT 'MEDIUM'")

        // 3. Exercise slot tier override.
        // Nullable to allow cascading fallback: Slot.tier -> Exercise.tier -> Default
        db.execSQL("ALTER TABLE exercise_slots ADD COLUMN tier TEXT")
    }
}
