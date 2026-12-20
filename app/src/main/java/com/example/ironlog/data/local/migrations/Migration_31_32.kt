package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Moves existing dumbbell exercises on the 2.5 kg default to 2 kg; kettlebells and deliberate custom increments stay unchanged.
val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE exercises SET preferredIncrementKg = 2.0 " +
                    "WHERE equipment = 'DUMBBELL' AND preferredIncrementKg = 2.5"
        )
    }
}