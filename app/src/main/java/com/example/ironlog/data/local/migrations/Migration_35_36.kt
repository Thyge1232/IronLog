package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Runs the orphan repair again for databases already at v35, since Room runs each migration once; safe because repaired databases have no orphans.
val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        recreateMissingParentWorkouts(db)
    }
}
