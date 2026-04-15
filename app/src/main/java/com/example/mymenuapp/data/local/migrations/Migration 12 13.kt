package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS muscle_group_targets (
                muscleGroup TEXT PRIMARY KEY NOT NULL,
                weeklyTarget INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
        """)
    }
}