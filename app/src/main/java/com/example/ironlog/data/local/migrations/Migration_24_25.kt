package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // SQLite cannot ALTER COLUMN, so a full table rebuild is required to add AUTOINCREMENT to the primary key.
        db.execSQL("""
            CREATE TABLE exercises_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                primaryMuscles TEXT NOT NULL,
                secondaryMuscles TEXT NOT NULL,
                isCustom INTEGER NOT NULL DEFAULT 0,
                parentId TEXT,
                equipment TEXT,
                notes TEXT,
                defaultCues TEXT NOT NULL,
                isDeleted INTEGER NOT NULL DEFAULT 0,
                movementPattern TEXT,
                brand TEXT,
                preferredIncrementKg REAL NOT NULL DEFAULT 2.5,
                sledWeightKg REAL NOT NULL DEFAULT 0.0
            )
        """)
        // Copy all rows including id=0 so Daisy Chain Triceps keeps its id.
        db.execSQL("INSERT INTO exercises_new SELECT * FROM exercises")
        val oldSeq = sequenceOf(db, "exercises")
        db.execSQL("DROP TABLE exercises")
        db.execSQL("ALTER TABLE exercises_new RENAME TO exercises")
        restoreSequence(db, "exercises", oldSeq)
    }
}
