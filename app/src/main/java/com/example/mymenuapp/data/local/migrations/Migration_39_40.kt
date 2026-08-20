package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 39 -> 40: Drops orphaned / unused database columns across 4 tables (PR-17, owner approved):
 *
 * 1. `exercises`: drops `defaultCues`, `parentId`, `movementPattern`, `sledWeightKg`.
 * 2. `planned_exercises`: drops deprecated `backoffPercentage` and `backoffSetCount`.
 * 3. `set_inputs`: drops `setGroupId`.
 * 4. `program_templates`: drops `mesoName`.
 *
 * Rebuilds the tables rather than `ALTER TABLE ... DROP COLUMN` for minSdk 28 (Android 9) compatibility.
 * All active training data, workouts, sets, exercises, and programs are preserved.
 * Indices and foreign keys are recreated.
 */
val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        migrateExercises(db)
        migratePlannedExercises(db)
        migrateSetInputs(db)
        migrateProgramTemplates(db)
    }

    private fun migrateExercises(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "exercises", "defaultCues") &&
            !hasColumn(db, "exercises", "parentId") &&
            !hasColumn(db, "exercises", "movementPattern") &&
            !hasColumn(db, "exercises", "sledWeightKg")
        ) return

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercises_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `primaryMuscles` TEXT NOT NULL,
                `secondaryMuscles` TEXT NOT NULL,
                `isCustom` INTEGER NOT NULL,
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
            INSERT INTO `exercises_new` (
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`,
                `equipment`, `notes`, `isDeleted`, `brand`, `preferredIncrementKg`
            )
            SELECT
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`,
                `equipment`, `notes`, `isDeleted`, `brand`, `preferredIncrementKg`
            FROM `exercises`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `exercises`")
        db.execSQL("ALTER TABLE `exercises_new` RENAME TO `exercises`")
    }

    private fun migratePlannedExercises(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "planned_exercises", "backoffPercentage") &&
            !hasColumn(db, "planned_exercises", "backoffSetCount")
        ) return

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
                `targetRpe`, `nextSessionTargetWeight`, `nextSessionTargetReps`, `nextSessionTargetRpe`
            )
            SELECT
                `id`, `exerciseId`, `workoutId`, `order`, `targetSets`, `targetReps`,
                `targetWeight`, `notes`, `createdAt`, `updatedAt`, `isDeleted`,
                `consecutive_failures`, `progression_preset`, `progressionStrategyJson`,
                `targetRpe`, `nextSessionTargetWeight`, `nextSessionTargetReps`, `nextSessionTargetRpe`
            FROM `planned_exercises`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `planned_exercises`")
        db.execSQL("ALTER TABLE `planned_exercises_new` RENAME TO `planned_exercises`")

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId` ON `planned_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_exerciseId` ON `planned_exercises` (`exerciseId`)")
    }

    private fun migrateSetInputs(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "set_inputs", "setGroupId")) return

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `set_inputs_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `plannedExerciseId` INTEGER NOT NULL,
                `setNumber` INTEGER NOT NULL,
                `reps` INTEGER NOT NULL,
                `rpe` REAL,
                `weight` REAL NOT NULL,
                `isCompleted` INTEGER NOT NULL,
                `isAutoGenerated` INTEGER NOT NULL,
                `volume` REAL NOT NULL,
                `estimated1RM` REAL NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`plannedExerciseId`) REFERENCES `planned_exercises`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `set_inputs_new` (
                `id`, `plannedExerciseId`, `setNumber`, `reps`, `rpe`, `weight`,
                `isCompleted`, `isAutoGenerated`, `volume`, `estimated1RM`,
                `createdAt`, `updatedAt`
            )
            SELECT
                `id`, `plannedExerciseId`, `setNumber`, `reps`, `rpe`, `weight`,
                `isCompleted`, `isAutoGenerated`, `volume`, `estimated1RM`,
                `createdAt`, `updatedAt`
            FROM `set_inputs`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `set_inputs`")
        db.execSQL("ALTER TABLE `set_inputs_new` RENAME TO `set_inputs`")

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_set_inputs_plannedExerciseId_isCompleted_createdAt` " +
                    "ON `set_inputs` (`plannedExerciseId`, `isCompleted`, `createdAt`)"
        )
    }

    private fun migrateProgramTemplates(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "program_templates", "mesoName")) return

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `program_templates_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `isActive` INTEGER NOT NULL,
                `isDraft` INTEGER NOT NULL,
                `blockType` TEXT NOT NULL,
                `currentWeek` INTEGER NOT NULL,
                `weekInBlock` INTEGER NOT NULL,
                `progressionScheme` TEXT,
                `createdAt` INTEGER NOT NULL,
                `auto_sync_targets` INTEGER NOT NULL DEFAULT 0,
                `rest_days_per_rotation` INTEGER NOT NULL DEFAULT -1
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `program_templates_new` (
                `id`, `name`, `isActive`, `isDraft`, `blockType`, `currentWeek`,
                `weekInBlock`, `progressionScheme`, `createdAt`, `auto_sync_targets`, `rest_days_per_rotation`
            )
            SELECT
                `id`, `name`, `isActive`, `isDraft`, `blockType`, `currentWeek`,
                `weekInBlock`, `progressionScheme`, `createdAt`, `auto_sync_targets`, `rest_days_per_rotation`
            FROM `program_templates`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `program_templates`")
        db.execSQL("ALTER TABLE `program_templates_new` RENAME TO `program_templates`")
    }

    private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
        db.query("PRAGMA table_info($table)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == column) return true
            }
        }
        return false
    }
}

val MIGRATION_40_41 = object : Migration(40, 41) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_39_40.migrate(db)
    }
}

