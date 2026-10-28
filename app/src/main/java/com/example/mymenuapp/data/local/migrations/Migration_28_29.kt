package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 28 -> 29: dropper fem døde kolonner via tabel-rebuild (minSdk 28; #84); seq bevares pr. tabel.
 */
val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        migrateProgramTemplates(db)
        migrateWorkoutDayTemplates(db)
        migrateExerciseSlots(db)
        migrateExercises(db)
        migratePlannedExercises(db)
    }

    private fun migrateProgramTemplates(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "program_templates", "volumeProfile")) return
        val oldSeq = sequenceOf(db, "program_templates")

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
                `mesoName` TEXT,
                `progressionScheme` TEXT,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `program_templates_new` (
                `id`, `name`, `isActive`, `isDraft`, `blockType`, `currentWeek`,
                `weekInBlock`, `mesoName`, `progressionScheme`, `createdAt`
            )
            SELECT
                `id`, `name`, `isActive`, `isDraft`, `blockType`, `currentWeek`,
                `weekInBlock`, `mesoName`, `progressionScheme`, `createdAt`
            FROM `program_templates`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `program_templates`")
        db.execSQL("ALTER TABLE `program_templates_new` RENAME TO `program_templates`")
        restoreSequence(db, "program_templates", oldSeq)
    }

    private fun migrateWorkoutDayTemplates(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "workout_day_templates", "volumeProfile")) return
        val oldSeq = sequenceOf(db, "workout_day_templates")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workout_day_templates_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `programId` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `orderIndex` INTEGER NOT NULL,
                `isRestDay` INTEGER NOT NULL,
                FOREIGN KEY(`programId`) REFERENCES `program_templates`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `workout_day_templates_new` (
                `id`, `programId`, `name`, `orderIndex`, `isRestDay`
            )
            SELECT
                `id`, `programId`, `name`, `orderIndex`, `isRestDay`
            FROM `workout_day_templates`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `workout_day_templates`")
        db.execSQL("ALTER TABLE `workout_day_templates_new` RENAME TO `workout_day_templates`")
        restoreSequence(db, "workout_day_templates", oldSeq)

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_workout_day_templates_programId` " +
                    "ON `workout_day_templates` (`programId`)"
        )
    }

    private fun migrateExerciseSlots(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "exercise_slots", "tier")) return
        val oldSeq = sequenceOf(db, "exercise_slots")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercise_slots_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `workoutDayId` INTEGER NOT NULL,
                `exerciseId` INTEGER NOT NULL,
                `orderIndex` INTEGER NOT NULL,
                `targetSets` INTEGER NOT NULL,
                `targetReps` INTEGER NOT NULL,
                `targetWeight` REAL,
                `targetRpe` REAL,
                `notes` TEXT,
                `progressionStrategyJson` TEXT,
                `progression_preset` TEXT,
                FOREIGN KEY(`workoutDayId`) REFERENCES `workout_day_templates`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `exercise_slots_new` (
                `id`, `workoutDayId`, `exerciseId`, `orderIndex`, `targetSets`,
                `targetReps`, `targetWeight`, `targetRpe`, `notes`,
                `progressionStrategyJson`, `progression_preset`
            )
            SELECT
                `id`, `workoutDayId`, `exerciseId`, `orderIndex`, `targetSets`,
                `targetReps`, `targetWeight`, `targetRpe`, `notes`,
                `progressionStrategyJson`, `progression_preset`
            FROM `exercise_slots`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `exercise_slots`")
        db.execSQL("ALTER TABLE `exercise_slots_new` RENAME TO `exercise_slots`")
        restoreSequence(db, "exercise_slots", oldSeq)

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_exercise_slots_workoutDayId` " +
                    "ON `exercise_slots` (`workoutDayId`)"
        )
    }

    private fun migrateExercises(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "exercises", "tier")) return
        val oldSeq = sequenceOf(db, "exercises")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercises_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `primaryMuscles` TEXT NOT NULL,
                `secondaryMuscles` TEXT NOT NULL,
                `isCustom` INTEGER NOT NULL,
                `parentId` TEXT,
                `equipment` TEXT,
                `notes` TEXT,
                `defaultCues` TEXT NOT NULL,
                `isDeleted` INTEGER NOT NULL,
                `movementPattern` TEXT,
                `brand` TEXT,
                `preferredIncrementKg` REAL NOT NULL,
                `sledWeightKg` REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO `exercises_new` (
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`,
                `parentId`, `equipment`, `notes`, `defaultCues`, `isDeleted`,
                `movementPattern`, `brand`, `preferredIncrementKg`, `sledWeightKg`
            )
            SELECT
                `id`, `name`, `primaryMuscles`, `secondaryMuscles`, `isCustom`,
                `parentId`, `equipment`, `notes`, `defaultCues`, `isDeleted`,
                `movementPattern`, `brand`, `preferredIncrementKg`, `sledWeightKg`
            FROM `exercises`
            """.trimIndent()
        )

        db.execSQL("DROP TABLE `exercises`")
        db.execSQL("ALTER TABLE `exercises_new` RENAME TO `exercises`")
        restoreSequence(db, "exercises", oldSeq)
    }

    private fun migratePlannedExercises(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "planned_exercises", "is_auto_prescribed")) return
        val oldSeq = sequenceOf(db, "planned_exercises")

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
        restoreSequence(db, "planned_exercises", oldSeq)

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId` ON `planned_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_exerciseId` ON `planned_exercises` (`exerciseId`)")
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

    private fun sequenceOf(db: SupportSQLiteDatabase, table: String): Long =
        db.query("SELECT seq FROM sqlite_sequence WHERE name = ?", arrayOf(table)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }

    // DROP TABLE fjerner sqlite_sequence-rækken; gendan max(oldSeq, max(id)) så id ikke genbruges.
    private fun restoreSequence(db: SupportSQLiteDatabase, table: String, oldSeq: Long) {
        val maxId = db.query("SELECT COALESCE(MAX(`id`), 0) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }
        val seq = maxOf(oldSeq, maxId)
        val hasRow = db.query("SELECT 1 FROM sqlite_sequence WHERE name = ?", arrayOf(table)).use {
            it.moveToFirst()
        }
        when {
            hasRow -> db.execSQL("UPDATE sqlite_sequence SET seq = ? WHERE name = ?", arrayOf(seq, table))
            seq > 0 -> db.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)", arrayOf(table, seq))
        }
    }
}
