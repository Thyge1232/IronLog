package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. SET_INPUTS – rekreér for at fjerne isFailure/isDropSet og tilføje setGroupId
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
                setGroupId INTEGER,
                volume REAL NOT NULL DEFAULT 0.0,
                estimated1RM REAL NOT NULL DEFAULT 0.0,
                painLevel INTEGER,
                painLocation TEXT,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                FOREIGN KEY (plannedExerciseId) REFERENCES planned_exercises(id) ON DELETE CASCADE
            )
        """)

        db.execSQL("""
            INSERT INTO set_inputs_new (
                id, plannedExerciseId, setNumber, reps, weight, rir, isCompleted, note,
                setType, volume, estimated1RM, painLevel, painLocation, createdAt, updatedAt
            )
            SELECT 
                id, plannedExerciseId, setNumber, reps, weight, rir, isCompleted, note,
                setType, volume, estimated1RM, painLevel, painLocation, createdAt, updatedAt
            FROM set_inputs
        """)

        db.execSQL("DROP TABLE set_inputs")
        db.execSQL("ALTER TABLE set_inputs_new RENAME TO set_inputs")

        // Opret de indekser, som Room forventer
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_set_inputs_plannedExerciseId ON set_inputs(plannedExerciseId)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_set_inputs_isCompleted ON set_inputs(isCompleted)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_set_inputs_setGroupId ON set_inputs(setGroupId)"
        )

        // 2. EXERCISE_EQUIVALENCE – ny tabel
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS exercise_equivalence (
                fromExerciseId INTEGER NOT NULL,
                toExerciseId INTEGER NOT NULL,
                ratio REAL NOT NULL,
                isUserDefined INTEGER NOT NULL DEFAULT 0,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                PRIMARY KEY (fromExerciseId, toExerciseId),
                FOREIGN KEY (fromExerciseId) REFERENCES exercises(id) ON DELETE CASCADE,
                FOREIGN KEY (toExerciseId) REFERENCES exercises(id) ON DELETE CASCADE
            )
        """)
    }
}