package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 39 -> 40: dropper fire døde kolonner via tabel-rebuild (minSdk 28; PR-17); seq bevares pr. tabel.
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
        val oldSeq = sequenceOf(db, "exercises")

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
        restoreSequence(db, "exercises", oldSeq)
    }

    private fun migratePlannedExercises(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "planned_exercises", "backoffPercentage") &&
            !hasColumn(db, "planned_exercises", "backoffSetCount")
        ) return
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
        restoreSequence(db, "planned_exercises", oldSeq)

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId` ON `planned_exercises` (`workoutId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_exerciseId` ON `planned_exercises` (`exerciseId`)")
    }

    private fun migrateSetInputs(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "set_inputs", "setGroupId")) return
        val oldSeq = sequenceOf(db, "set_inputs")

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
        restoreSequence(db, "set_inputs", oldSeq)

        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_set_inputs_plannedExerciseId_isCompleted_createdAt` " +
                    "ON `set_inputs` (`plannedExerciseId`, `isCompleted`, `createdAt`)"
        )
    }

    private fun migrateProgramTemplates(db: SupportSQLiteDatabase) {
        if (!hasColumn(db, "program_templates", "mesoName")) return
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
        restoreSequence(db, "program_templates", oldSeq)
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

internal fun sequenceOf(db: SupportSQLiteDatabase, table: String): Long =
    db.query("SELECT seq FROM sqlite_sequence WHERE name = ?", arrayOf(table)).use { cursor ->
        if (cursor.moveToFirst()) cursor.getLong(0) else 0L
    }

// DROP TABLE fjerner tabelens sqlite_sequence-række; gendan max(oldSeq, max(id))
// så næste AUTOINCREMENT-id ikke genbruger et slettet id.
internal fun restoreSequence(db: SupportSQLiteDatabase, table: String, oldSeq: Long) {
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

/** 40 -> 41: kun versionsløft; må ikke genkøre 39 -> 40 (skemaet er identisk). */
val MIGRATION_40_41 = object : Migration(40, 41) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Ingen skemaændring: 40.json og 41.json har samme identityHash.
    }
}

/** 41 -> 42: `previousTargetWeight` holds the slot weight a finished session replaced; NULL until then. */
val MIGRATION_41_42 = object : Migration(41, 42) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercise_slots ADD COLUMN previousTargetWeight REAL")
    }
}

val MIGRATION_42_43 = object : Migration(42, 43) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_pw_day_completed_date` ON `planned_workouts` (`dayId`, `isCompleted`, `scheduledDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_pw_program_completed_date` ON `planned_workouts` (`programId`, `isCompleted`, `scheduledDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_slots_exerciseId` ON `exercise_slots` (`exerciseId`)")
        db.execSQL("DROP TABLE IF EXISTS `exercise_equivalence`")
    }
}

val MIGRATION_43_44 = object : Migration(43, 44) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `startingWeightKg` REAL NOT NULL DEFAULT 0.0")
    }
}

val MIGRATION_44_45 = object : Migration(44, 45) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_exercises_workoutId_order` ON `planned_exercises` (`workoutId`, `order`)")
    }
}
