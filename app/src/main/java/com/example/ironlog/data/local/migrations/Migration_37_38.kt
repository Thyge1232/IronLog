package com.example.ironlog.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Drops the unused rpe_trend, deload_suggestions and deload_modifiers tables; IF EXISTS tolerates backups that never had them.
val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `rpe_trend`")
        db.execSQL("DROP TABLE IF EXISTS `deload_suggestions`")
        db.execSQL("DROP TABLE IF EXISTS `deload_modifiers`")
    }
}
