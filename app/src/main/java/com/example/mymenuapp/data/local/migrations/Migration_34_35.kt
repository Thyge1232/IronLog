package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Drops the orphaned `cues` column from `planned_exercises`.
 *
 * `cues` was removed from the Kotlin entity between v25 and v26, but MIGRATION_25_26 was a
 * no-op ("handled in a code-only refactor") — and deleting a field from a data class does
 * not drop the column from SQLite. Any database physically created at v25 or earlier
 * therefore still carries the column, so Room's schema validation on open finds an
 * unexpected column and throws, crashing the app at startup. Caught by MigrationTest's
 * 8→current and 25→current cases.
 *
 * Rebuilds the table rather than using `ALTER TABLE ... DROP COLUMN`: that statement needs
 * SQLite 3.35+, i.e. Android 12 / API 31, while this app's minSdk is 28. The rebuild works
 * on every supported version.
 *
 * Databases that never had the column — anything created at v26+, which is every real
 * install we know of — skip the rebuild entirely. That is a safety property, not an
 * optimisation. `set_inputs` references `planned_exercises` with `ON DELETE CASCADE`, and
 * SQLite's `DROP TABLE` performs an implicit `DELETE FROM` when foreign key enforcement is
 * on, which fires that cascade and takes every logged set with it. Measured on a real
 * database: 7,783 sets to 3, migration reporting success. Nothing can prevent this from
 * inside the migration — `PRAGMA foreign_keys` is a no-op inside a transaction and Room
 * runs migrations in one, while `defer_foreign_keys` postpones the *check* and not the
 * cascading *action* (both verified, not assumed). Enforcement happens to be off today, so
 * the rebuild is survivable; not running it at all is what makes it safe.
 *
 * Repairs orphaned rows first — see [recreateMissingParentWorkouts] for why that has to
 * happen before the rebuild, not after.
 */
val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(db: SupportSQLiteDatabase) {
        recreateMissingParentWorkouts(db)

        if (!hasCuesColumn(db)) return

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `planned_exercises_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `exerciseId` INTEGER NOT NULL,
                `workoutId` INTEGER NOT NULL,
                `order` INTEGER NOT NULL,
                `targetSets` INTEGER NOT NULL,
                `targetReps` INTEGER NOT NULL,
                `targetWeight` REAL,
                `notes` TEXT,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                `isDeleted` INTEGER NOT NULL DEFAULT 0,
                `consecutive_failures` INTEGER NOT NULL DEFAULT 0,
                `progression_preset` TEXT DEFAULT 'BLOCK_DEFAULT',
                `progressionStrategyJson` TEXT,
                `targetRpe` REAL,
                `backoffPercentage` REAL,
                `backoffSetCount` INTEGER,
                `nextSessionTargetWeight` REAL,
                `nextSessionTargetReps` INTEGER,
                `nextSessionTargetRpe` REAL,
                FOREIGN KEY(`workoutId`) REFERENCES `planned_workouts`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `planned_exercises_new` (
                `id`, `exerciseId`, `workoutId`, `order`, `targetSets`, `targetReps`,
                `targetWeight`, `notes`, `createdAt`, `updatedAt`, `isDeleted`,
                `consecutive_failures`, `progression_preset`, `progressionStrategyJson`,
                `targetRpe`, `backoffPercentage`, `backoffSetCount`,
                `nextSessionTargetWeight`, `nextSessionTargetReps`, `nextSessionTargetRpe`
            )
            SELECT
                `id`, `exerciseId`, `workoutId`, `order`, `targetSets`, `targetReps`,
                `targetWeight`, `notes`, `createdAt`, `updatedAt`, `isDeleted`,
                `consecutive_failures`, `progression_preset`, `progressionStrategyJson`,
                `targetRpe`, `backoffPercentage`, `backoffSetCount`,
                `nextSessionTargetWeight`, `nextSessionTargetReps`, `nextSessionTargetRpe`
            FROM `planned_exercises`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `planned_exercises`")
        db.execSQL("ALTER TABLE `planned_exercises_new` RENAME TO `planned_exercises`")

        // Indices belong to the dropped table, so they must be recreated.
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId` ON `planned_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_exerciseId` ON `planned_exercises` (`exerciseId`)")
    }
}

/**
 * Whether this database physically carries the leftover `cues` column, and therefore needs
 * the table rebuilt at all. Room's schema validation looks at the real table, not at what
 * the entity declares, so this is the same question it will ask a moment later.
 */
private fun hasCuesColumn(db: SupportSQLiteDatabase): Boolean {
    val cursor = db.query("PRAGMA table_info(planned_exercises)")
    cursor.use {
        val nameIndex = it.getColumnIndexOrThrow("name")
        while (it.moveToNext()) {
            if (it.getString(nameIndex) == "cues") return true
        }
    }
    return false
}

/**
 * Gives every `planned_exercises` row pointing at a non-existent workout its parent back.
 *
 * The real database this was written for carries five such rows — a complete leg session
 * logged on 2024-07-30, 18 completed sets — whose `planned_workouts` row is gone. They are
 * invisible in the app (nothing renders an exercise without a workout to hang it under),
 * so the loss went unnoticed for two years.
 *
 * This has to run *before* the rebuild above, and it is not merely cosmetic. The rebuilt
 * table declares `FOREIGN KEY(workoutId) REFERENCES planned_workouts(id)`, so if foreign
 * key enforcement is ever on when this migration runs, the copy fails with
 * `FOREIGN KEY constraint failed` and Room — correctly configured without
 * `fallbackToDestructiveMigration()` — turns that into a crash on startup. It happens to be
 * off today (Room 2.7.2 never issues `PRAGMA foreign_keys = ON` itself, and this app only
 * toggles it inside `BackupRepository`), so the orphans currently slip through unenforced.
 * Depending on that is depending on a default nobody chose; repairing the data removes the
 * dependency instead.
 *
 * Deleting the orphans would also satisfy the constraint, in one line. It is not what this
 * does: the rows are real training history, and a schema fix is not a licence to discard it.
 *
 * Reconstructed rather than invented, from what the orphans themselves record: the date
 * comes from their own `createdAt`, `programId`/`dayId` from the workout nearest in time,
 * and `isCompleted` is true only if every set underneath was actually completed.
 *
 * "Nearest in time" is expressed as first-at-or-after, else last-before, rather than the
 * more obvious `ORDER BY abs(w.createdAt - orphan.createdAt) LIMIT 1`: SQLite resolves
 * correlated references in a subquery's `WHERE` but not in its `ORDER BY`, so the tidier
 * form fails with `no such column: orphan.createdAt`.
 *
 * Idempotent, and MIGRATION_35_36 relies on that: it selects orphans, so a second run over
 * a repaired database matches nothing and inserts nothing.
 */
internal fun recreateMissingParentWorkouts(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        INSERT INTO `planned_workouts` (
            `id`, `scheduledDate`, `programId`, `dayId`, `dayType`,
            `isCompleted`, `createdAt`, `updatedAt`
        )
        SELECT
            orphan.`workoutId`,
            date(orphan.`createdAt` / 1000, 'unixepoch'),
            COALESCE(
                (
                    SELECT w.`programId` FROM `planned_workouts` w
                    WHERE w.`createdAt` >= orphan.`createdAt`
                    ORDER BY w.`createdAt` LIMIT 1
                ),
                (
                    SELECT w.`programId` FROM `planned_workouts` w
                    WHERE w.`createdAt` < orphan.`createdAt`
                    ORDER BY w.`createdAt` DESC LIMIT 1
                ),
                0
            ),
            COALESCE(
                (
                    SELECT w.`dayId` FROM `planned_workouts` w
                    WHERE w.`createdAt` >= orphan.`createdAt`
                    ORDER BY w.`createdAt` LIMIT 1
                ),
                (
                    SELECT w.`dayId` FROM `planned_workouts` w
                    WHERE w.`createdAt` < orphan.`createdAt`
                    ORDER BY w.`createdAt` DESC LIMIT 1
                ),
                0
            ),
            NULL,
            (
                SELECT CASE WHEN count(*) > 0 AND min(s.`isCompleted`) = 1 THEN 1 ELSE 0 END
                FROM `planned_exercises` pe
                JOIN `set_inputs` s ON s.`plannedExerciseId` = pe.`id`
                WHERE pe.`workoutId` = orphan.`workoutId`
            ),
            orphan.`createdAt`,
            orphan.`createdAt`
        FROM (
            SELECT pe.`workoutId` AS `workoutId`, min(pe.`createdAt`) AS `createdAt`
            FROM `planned_exercises` pe
            LEFT JOIN `planned_workouts` w ON w.`id` = pe.`workoutId`
            WHERE w.`id` IS NULL
            GROUP BY pe.`workoutId`
        ) AS orphan
        """.trimIndent()
    )
}
