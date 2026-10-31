package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_21_22 = object : Migration(21, 22) {

    override fun migrate(db: SupportSQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE program_templates_new (
                id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                isActive INTEGER NOT NULL,
                isDraft INTEGER NOT NULL,
                blockType TEXT NOT NULL,
                currentWeek INTEGER NOT NULL,
                weekInBlock INTEGER NOT NULL,
                mesoName TEXT,
                progressionScheme TEXT,
                createdAt INTEGER NOT NULL
            )
        """)

        db.execSQL("""
            INSERT INTO program_templates_new (
                id,
                name,
                isActive,
                isDraft,
                blockType,
                currentWeek,
                weekInBlock,
                mesoName,
                progressionScheme,
                createdAt
            )
            SELECT
                id,
                name,
                isActive,
                isDraft,
                COALESCE(blockType, 'ACCUMULATION'),
                currentWeek,
                1,
                mesoName,
                progressionScheme,
                createdAt
            FROM program_templates
        """)

        val oldSeq = sequenceOf(db, "program_templates")
        db.execSQL("DROP TABLE program_templates")

        db.execSQL("""
            ALTER TABLE program_templates_new
            RENAME TO program_templates
        """)
        restoreSequence(db, "program_templates", oldSeq)
    }
}
