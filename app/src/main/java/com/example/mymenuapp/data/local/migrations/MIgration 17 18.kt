package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase


val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercise_slots ADD COLUMN progression_preset TEXT")
        // Ingen backfill – en NULL-læses som BLOCK_DEFAULT (ProgressionPreset.fromStored).
    }
}