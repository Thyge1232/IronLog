package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Drops orphaned cues column via table rebuild (minSdk 28).
// Databases without cues skip the rebuild; repairs orphans first.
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

        val oldSeq = sequenceOf(db, "planned_exercises")
        db.execSQL("DROP TABLE `planned_exercises`")
        db.execSQL("ALTER TABLE `planned_exercises_new` RENAME TO `planned_exercises`")
        restoreSequence(db, "planned_exercises", oldSeq)

        // Indices belong to the dropped table, so they must be recreated.
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId` ON `planned_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_exerciseId` ON `planned_exercises` (`exerciseId`)")
    }
}

// True if the table physically carries the cues column (schema check).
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

// Restores missing parent planned_workouts rows for orphaned planned_exercises before rebuild.
// Preserves real training history using orphan's createdAt and nearest workout metadata.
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
