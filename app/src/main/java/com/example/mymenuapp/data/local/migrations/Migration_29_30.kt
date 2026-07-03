package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Fortryd 27 -> 28
        db.execSQL(
            "ALTER TABLE program_templates ADD COLUMN auto_sync_targets INTEGER NOT NULL DEFAULT 0"
        )
    }
}
