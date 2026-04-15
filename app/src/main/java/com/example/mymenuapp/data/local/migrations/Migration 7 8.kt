package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// FASE 0 MIGRATION: Version 7 → 8
//
// SET_INPUTS (tabel-rekreation påkrævet):
//   - Fjernet:  date kolonne (dato hentes via join-kæde)
//   - Ændret:   volume Double? → REAL NOT NULL DEFAULT 0.0
//   - Ændret:   estimated1RM Double? → REAL NOT NULL DEFAULT 0.0
//   - Tilføjet: createdAt INTEGER NOT NULL DEFAULT 0
//   - Tilføjet: updatedAt INTEGER NOT NULL DEFAULT 0
//   - Tilføjet: Index på isCompleted (Hard Set queries)
//   Backfill: volume = weight * reps, estimated1RM via Brzycki-formel
//
// PLANNED_EXERCISES (tabel-rekreation påkrævet):
//   - Fjernet:  dayId kolonne (redundant — tilgås via workoutId → PlannedWorkout → dayId)
//   - Tilføjet: createdAt INTEGER NOT NULL DEFAULT 0
//   - Tilføjet: updatedAt INTEGER NOT NULL DEFAULT 0
//   - Tilføjet: ForeignKey constraint på workoutId (ON DELETE CASCADE)
//   - Tilføjet: Index på exerciseId
//
// PLANNED_WORKOUTS (ALTER TABLE — ingen rekreation):
//   - Tilføjet: createdAt INTEGER NOT NULL DEFAULT 0
//   - Tilføjet: updatedAt INTEGER NOT NULL DEFAULT 0
//
// VIGTIGT: Tabel-rekreation er nødvendig fordi SQLite ikke understøtter
// DROP COLUMN eller ændring af kolonne-nullability direkte.

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {

        // ═══════════════════════════════════════════
        // 1. SET_INPUTS — Rekreer tabel
        // ═══════════════════════════════════════════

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

        // Kopier eksisterende data. Backfill volume og estimated1RM for sæt der mangler dem.
        // Brzycki-formlen i SQL: weight / (1.0278 - 0.0278 * reps)
        // Fallback til 0.0 ved ugyldige input (0 reps, 0 vægt, > 10 reps for 1RM).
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

        // ═══════════════════════════════════════════
        // 2. PLANNED_EXERCISES — Rekreer tabel
        // ═══════════════════════════════════════════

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

        // Kopier data — dayId droppes her.
        // cues var tidligere en List<String> gemt som "||"-separeret streng i TEXT-kolonnen.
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

        // ═══════════════════════════════════════════
        // 3. PLANNED_WORKOUTS — Tilføj kolonner via ALTER TABLE
        // ═══════════════════════════════════════════

        db.execSQL(
            "ALTER TABLE planned_workouts ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "ALTER TABLE planned_workouts ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0"
        )
    }
}