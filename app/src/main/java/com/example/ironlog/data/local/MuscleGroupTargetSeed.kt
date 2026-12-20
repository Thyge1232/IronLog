package com.example.ironlog.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.getDefaultTarget

// Seeds defaults from [getDefaultTarget] with INSERT OR IGNORE, never REPLACE, so saved targets survive.
internal fun seedMuscleGroupTargets(db: SupportSQLiteDatabase, nowMillis: Long) {
    MuscleGroup.entries.forEach { muscle ->
        db.execSQL(
            "INSERT OR IGNORE INTO muscle_group_targets (muscleGroup, weeklyTarget, updatedAt) " +
                "VALUES (?, ?, ?)",
            arrayOf(muscle.name, getDefaultTarget(muscle), nowMillis)
        )
    }
}

// Runs only in onCreate; in onOpen it would re-add rows that a backup restore removed.
internal object MuscleGroupTargetSeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        seedMuscleGroupTargets(db, System.currentTimeMillis())
    }
}
