package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE program_templates ADD COLUMN blockType TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE program_templates ADD COLUMN mesoName TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE program_templates ADD COLUMN progressionScheme TEXT DEFAULT NULL")
    }
}