package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// sessionFatigueRating INTEGER -> REAL so post-session survey can store 0.5 steps (#1).
// Standard table rebuild; CAST preserves every existing row.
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
        val oldSeq = sequenceOf(db, "planned_workouts")
        db.execSQL("DROP TABLE `planned_workouts`")
        db.execSQL("ALTER TABLE `planned_workouts_new` RENAME TO `planned_workouts`")
        restoreSequence(db, "planned_workouts", oldSeq)
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `idx_pw_date_completed`
            ON `planned_workouts` (`scheduledDate`, `isCompleted`)
            """.trimIndent()
        )
    }
}
