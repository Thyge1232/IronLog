package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Add tier classification to the master exercise library; default TIER_3 avoids nullability issues on existing rows.
        db.execSQL("ALTER TABLE exercises ADD COLUMN tier TEXT NOT NULL DEFAULT 'TIER_3_ACCESSORY'")

        // 2. Add auto-prescribe flag to planned exercises (1 = true, 0 = false) so the UI can override Matrix prescriptions manually.
        db.execSQL("ALTER TABLE planned_exercises ADD COLUMN is_auto_prescribed INTEGER NOT NULL DEFAULT 1")
    }
}
