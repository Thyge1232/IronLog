package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Tjek og tilføj kolonner (hvis de ikke findes)
        val cursor = db.query("PRAGMA table_info(exercises)")
        val existingColumns = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            existingColumns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
        cursor.close()

        if (!existingColumns.contains("preferredIncrementKg")) {
            db.execSQL("ALTER TABLE exercises ADD COLUMN preferredIncrementKg REAL NOT NULL DEFAULT 2.5")
        }
        if (!existingColumns.contains("sledWeightKg")) {
            db.execSQL("ALTER TABLE exercises ADD COLUMN sledWeightKg REAL NOT NULL DEFAULT 0")
        }

        // Fjern gamle indices på set_inputs
        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_plannedExerciseId")
        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_isCompleted")
        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_setGroupId")

        // Opret composite index
        db.execSQL("CREATE INDEX IF NOT EXISTS index_set_inputs_plannedExerciseId_isCompleted_createdAt ON set_inputs(plannedExerciseId, isCompleted, createdAt)")

        // Opret index på planned_workouts
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_pw_date_completed ON planned_workouts(scheduledDate, isCompleted)")
    }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Samme logik som 18→19 (idempotent – kan køre igen)
        val cursor = db.query("PRAGMA table_info(exercises)")
        val existingColumns = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            existingColumns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
        cursor.close()

        if (!existingColumns.contains("preferredIncrementKg")) {
            db.execSQL("ALTER TABLE exercises ADD COLUMN preferredIncrementKg REAL NOT NULL DEFAULT 2.5")
        }
        if (!existingColumns.contains("sledWeightKg")) {
            db.execSQL("ALTER TABLE exercises ADD COLUMN sledWeightKg INTEGER NOT NULL DEFAULT 0")
        }

        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_plannedExerciseId")
        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_isCompleted")
        db.execSQL("DROP INDEX IF EXISTS index_set_inputs_setGroupId")

        db.execSQL("CREATE INDEX IF NOT EXISTS index_set_inputs_plannedExerciseId_isCompleted_createdAt ON set_inputs(plannedExerciseId, isCompleted, createdAt)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_pw_date_completed ON planned_workouts(scheduledDate, isCompleted)")
    }
}