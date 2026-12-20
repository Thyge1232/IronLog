package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase


val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercise_slots ADD COLUMN progression_preset TEXT")
        // No backfill: a NULL is read as BLOCK_DEFAULT by ProgressionPreset.fromStored.
    }
}