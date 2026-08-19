package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Drops `defaultCues`, `movementPattern` and `sledWeightKg` from `exercises` (PR-16, owner's call).
 *
 * None of the three had a reader: outside `ExerciseSeedData` they had 2, 2 and 6 hits, all in the
 * entity itself or in older migrations — nothing in `ui/`, nothing in `data/repository/`, nothing
 * in the tests. `movementPattern` and `sledWeightKg` are also empty in fact, NULL and 0 on 152 of
 * 152 exercises in the owner's 2026-08-17 backup. `defaultCues` did carry text on 62 of them; the
 * owner was told that before choosing, and the text survives in the backup exports and in
 * `ExerciseSeedData.kt`'s git history.
 *
 * Rebuilds the table rather than `ALTER TABLE ... DROP COLUMN`, which needs SQLite 3.35+ (API 31)
 * against this app's minSdk of 28 — same reasoning as MIGRATION_34_35 and MIGRATION_36_37.
 *
 * **Why this rebuild needs no guard and recreates no index.** MIGRATION_34_35 had to skip its
 * rebuild because `DROP TABLE` on a parent fires `ON DELETE CASCADE` and once took 7,783 sets with
 * it. `exercises` is a leaf in the declared schema: no entity names it in a `foreignKeys` block
 * (checked in `app/schemas/.../39.json` — `planned_exercises.exerciseId` and
 * `exercise_slots.exerciseId` are plain indexed columns, not declared foreign keys), and it carries
 * no indices of its own, so there is nothing to cascade to and nothing to recreate.
 *
 * **The rename-first order is what preserves the AUTOINCREMENT counter.** Copying rows with
 * explicit ids raises `sqlite_sequence` to `max(id)` on its own, which is enough only while the old
 * counter equals `max(id)`. It need not: `BackupRepository` clears and reinserts `exercises`, and
 * the run recorded in `ZeroIdNormalizer` left the counter at 158 over an emptied table. Dropping
 * the old table first would delete that row before it could be read, so the old table is renamed
 * aside instead and its counter carried over below.
 */
val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` RENAME TO `exercises_old`")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercises` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `primaryMuscles` TEXT NOT NULL,
                `secondaryMuscles` TEXT NOT NULL,
                `isCustom` INTEGER NOT NULL,
                `parentId` TEXT,
                `equipment` TEXT,
                `notes` TEXT,
                `isDeleted` INTEGER NOT NULL,
                `brand` TEXT,
                `preferredIncrementKg` REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `exercises` (
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`, `parentId`,
                `equipment`, `notes`, `isDeleted`, `brand`, `preferredIncrementKg`
            )
            SELECT
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`, `parentId`,
                `equipment`, `notes`, `isDeleted`, `brand`, `preferredIncrementKg`
            FROM `exercises_old`
            """.trimIndent()
        )

        // COALESCE, not a bare subquery: `max(seq, NULL)` is NULL in SQLite, so a table that never
        // had an AUTOINCREMENT insert would wipe the counter rather than leave it alone.
        db.execSQL(
            """
            UPDATE `sqlite_sequence`
            SET `seq` = max(
                `seq`,
                COALESCE((SELECT `seq` FROM `sqlite_sequence` WHERE `name` = 'exercises_old'), 0)
            )
            WHERE `name` = 'exercises'
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `exercises_old`")
    }
}
