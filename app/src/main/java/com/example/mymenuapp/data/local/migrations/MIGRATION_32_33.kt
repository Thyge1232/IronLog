package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Pakke B: freeze session duration + periodization marker onto the workout row so
// block-scoped PRs and historical reports survive later program advances / deletes.
// All four columns NULLABLE, no default: old rows + custom sessions carry NULL
// ("unknown"). Room/SQLite allow adding nullable columns without a default value.
// NO backfill: backfilling blockType from the *current* program would mislabel
// sessions whose program has since advanced (owner decision).
val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN durationMinutes INTEGER")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN blockType TEXT")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN weekInBlock INTEGER")
        db.execSQL("ALTER TABLE planned_workouts ADD COLUMN sessionStartedAt INTEGER")
    }
}