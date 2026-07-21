package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // No-op: Schema change was handled in code-only refactor.
        // Migration required to satisfy Room's version chain 25 → 26 → 27.
    }
}