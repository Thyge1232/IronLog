package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds `planned_workouts.bodyweightKg` (AC6).
 *
 * A plain `ALTER TABLE ... ADD COLUMN`, which SQLite has always supported — unlike DROP COLUMN,
 * which forced the table rebuilds in MIGRATION_34_35 and MIGRATION_36_37. Nothing is copied, so
 * nothing can be lost.
 *
 * Nullable with no default on purpose. NULL means the lifter did not weigh themselves, and every
 * row that exists today is exactly that. A default of 0.0 would turn two years of silence into
 * two years of a lifter weighing nothing, which any trend built on the column would then have to
 * defend against — the same distinction `sleepQuality` and `lifeStress` already keep, and the one
 * `ProgressionEngine` keeps for a missing RPE.
 */
val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `planned_workouts` ADD COLUMN `bodyweightKg` REAL")
    }
}
