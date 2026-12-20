package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Recreates SET_INPUTS and PLANNED_EXERCISES because SQLite cannot drop columns or change nullability; backfills volume and e1RM via Brzycki.

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {

        // 1. SET_INPUTS: recreate table.

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS set_inputs_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                plannedExerciseId INTEGER NOT NULL,
                setNumber INTEGER NOT NULL,
                reps INTEGER NOT NULL,
                weight REAL NOT NULL,
                rir INTEGER,
                isCompleted INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL DEFAULT '',
                setType TEXT NOT NULL DEFAULT 'WORKING',
                isFailure INTEGER NOT NULL DEFAULT 0,
                isDropSet INTEGER NOT NULL DEFAULT 0,
                volume REAL NOT NULL DEFAULT 0.0,
                estimated1RM REAL NOT NULL DEFAULT 0.0,
                painLevel INTEGER,
                painLocation TEXT,
                createdAt INTEGER NOT NULL DEFAULT 0,
                updatedAt INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (plannedExerciseId) REFERENCES planned_exercises(id) ON DELETE CASCADE
            )
        """)

        // Copy existing data; backfill volume and estimated1RM with Brzycki: weight / (1.0278 - 0.0278 * reps), 0.0 on invalid input.
        db.execSQL("""
            INSERT INTO set_inputs_new
            (id, plannedExerciseId, setNumber, reps, weight, rir, isCompleted, note,
             setType, isFailure, isDropSet, volume, estimated1RM, painLevel, painLocation,
             createdAt, updatedAt)
            SELECT
                id,
                plannedExerciseId,
                setNumber,
                reps,
                weight,
                rir,
                isCompleted,
                note,
                setType,
                isFailure,
                isDropSet,
                CASE
                    WHEN weight > 0 AND reps > 0
                    THEN weight * reps
                    ELSE COALESCE(volume, 0.0)
                END,
                CASE
                    WHEN weight > 0 AND reps > 0 AND reps <= 10
                    THEN weight / (1.0278 - 0.0278 * reps)
                    ELSE COALESCE(estimated1RM, 0.0)
                END,
                painLevel,
                painLocation,
                0,
                0
            FROM set_inputs
        """)

        db.execSQL("DROP TABLE set_inputs")
        db.execSQL("ALTER TABLE set_inputs_new RENAME TO set_inputs")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_set_inputs_plannedExerciseId ON set_inputs(plannedExerciseId)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_set_inputs_isCompleted ON set_inputs(isCompleted)"
        )

        // 2. PLANNED_EXERCISES: recreate table.

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS planned_exercises_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                exerciseId INTEGER NOT NULL,
                workoutId INTEGER NOT NULL,
                `order` INTEGER NOT NULL,
                targetSets INTEGER NOT NULL,
                targetReps TEXT NOT NULL,
                targetRir TEXT NOT NULL,
                targetWeight REAL,
                notes TEXT,
                cues TEXT NOT NULL DEFAULT '',
                createdAt INTEGER NOT NULL DEFAULT 0,
                updatedAt INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (workoutId) REFERENCES planned_workouts(id) ON DELETE CASCADE
            )
        """)

        // Copy data here; cues was previously a List<String> stored as a "||"-separated TEXT string.
        db.execSQL("""
            INSERT INTO planned_exercises_new
            (id, exerciseId, workoutId, `order`, targetSets, targetReps, targetRir,
             targetWeight, notes, cues, createdAt, updatedAt)
            SELECT
                id,
                exerciseId,
                workoutId,
                `order`,
                targetSets,
                targetReps,
                targetRir,
                targetWeight,
                notes,
                cues,
                0,
                0
            FROM planned_exercises
        """)

        db.execSQL("DROP TABLE planned_exercises")
        db.execSQL("ALTER TABLE planned_exercises_new RENAME TO planned_exercises")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_planned_exercises_workoutId ON planned_exercises(workoutId)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_planned_exercises_exerciseId ON planned_exercises(exerciseId)"
        )

        // 3. PLANNED_WORKOUTS: add columns via ALTER TABLE.

        db.execSQL(
            "ALTER TABLE planned_workouts ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "ALTER TABLE planned_workouts ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0"
        )
    }
}