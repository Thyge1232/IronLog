package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_22_23 = object : Migration(22, 23) {

    override fun migrate(db: SupportSQLiteDatabase) {

        db.execSQL("ALTER TABLE planned_exercises ADD COLUMN progression_preset TEXT DEFAULT 'BLOCK_DEFAULT'")
        db.execSQL("ALTER TABLE planned_exercises ADD COLUMN consecutive_failures INTEGER NOT NULL DEFAULT 0")
    }
}