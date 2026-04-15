package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE planned_exercises ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0"
        )
    }
}