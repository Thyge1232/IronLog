package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_23_24 = object : Migration(23, 24) {

    override fun migrate(db: SupportSQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE planned_exercises_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                exerciseId INTEGER NOT NULL,
                workoutId INTEGER NOT NULL,
                `order` INTEGER NOT NULL,
                targetSets INTEGER NOT NULL,
                targetReps INTEGER NOT NULL,
                targetWeight REAL,
                notes TEXT,
                cues TEXT,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                isDeleted INTEGER NOT NULL DEFAULT 0,

                progressionStrategyJson TEXT,
                targetRpe REAL,
                backoffPercentage REAL,
                backoffSetCount INTEGER,

                nextSessionTargetWeight REAL,
                nextSessionTargetReps INTEGER,
                nextSessionTargetRpe REAL,

                consecutive_failures INTEGER NOT NULL DEFAULT 0,
                progression_preset TEXT DEFAULT 'BLOCK_DEFAULT',

                FOREIGN KEY(workoutId)
                    REFERENCES planned_workouts(id)
                    ON DELETE CASCADE
            )
        """)

        db.execSQL("""
            INSERT INTO planned_exercises_new
            SELECT
                id,
                exerciseId,
                workoutId,
                `order`,
                targetSets,
                targetReps,
                targetWeight,
                notes,
                cues,
                createdAt,
                updatedAt,
                isDeleted,

                progressionStrategyJson,
                targetRpe,
                backoffPercentage,
                backoffSetCount,

                nextSessionTargetWeight,
                nextSessionTargetReps,
                nextSessionTargetRpe,

                COALESCE(consecutive_failures, consecutiveFailures, 0),
                progression_preset
            FROM planned_exercises
        """)

        val oldSeq = sequenceOf(db, "planned_exercises")
        db.execSQL("DROP TABLE planned_exercises")

        db.execSQL("""
            ALTER TABLE planned_exercises_new
            RENAME TO planned_exercises
        """)
        restoreSequence(db, "planned_exercises", oldSeq)

        db.execSQL("""
            CREATE INDEX index_planned_exercises_workoutId
            ON planned_exercises(workoutId)
        """)

        db.execSQL("""
            CREATE INDEX index_planned_exercises_exerciseId
            ON planned_exercises(exerciseId)
        """)
    }
}
