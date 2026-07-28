package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// #1: sessionFatigueRating INTEGER -> REAL so the post-session RPE survey can store
// honest 0.5 steps (an Int column would force rounding = a lie about recovery data).
// SQLite cannot change a column type in place, so this is the standard 12-step table
// rebuild. CAST preserves every existing row exactly (small integer values map to REAL
// with no precision loss; NULL stays NULL). Column list mirrors PlannedWorkout 1:1.
val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `planned_workouts_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `scheduledDate` TEXT NOT NULL,
                `programId` INTEGER NOT NULL,
                `dayId` INTEGER NOT NULL,
                `dayType` TEXT,
                `isCompleted` INTEGER NOT NULL,
                `sleepQuality` INTEGER,
                `lifeStress` INTEGER,
                `sessionFatigueRating` REAL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `planned_workouts_new` (
                `id`, `scheduledDate`, `programId`, `dayId`, `dayType`,
                `isCompleted`, `sleepQuality`, `lifeStress`, `sessionFatigueRating`,
                `createdAt`, `updatedAt`
            )
            SELECT
                `id`, `scheduledDate`, `programId`, `dayId`, `dayType`,
                `isCompleted`, `sleepQuality`, `lifeStress`,
                CAST(`sessionFatigueRating` AS REAL),
                `createdAt`, `updatedAt`
            FROM `planned_workouts`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `planned_workouts`")
        db.execSQL("ALTER TABLE `planned_workouts_new` RENAME TO `planned_workouts`")
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `idx_pw_date_completed`
            ON `planned_workouts` (`scheduledDate`, `isCompleted`)
            """.trimIndent()
        )
    }
}