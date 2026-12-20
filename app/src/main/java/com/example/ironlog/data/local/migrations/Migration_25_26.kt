package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // No-op migration: the schema change was handled in a code-only refactor; this keeps Room's 25 -> 26 -> 27 version chain.
    }
}