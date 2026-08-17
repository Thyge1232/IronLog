package com.example.mymenuapp.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.getDefaultTarget

/**
 * One row per muscle group, so "no saved baseline" cannot be a state the app has to answer for.
 *
 * `INSERT OR IGNORE`, never the DAO's `saveTargets` — that one is `OnConflictStrategy.REPLACE` and
 * would write a lifter's own number away. The values are read from [getDefaultTarget] rather than
 * listed here, so the defaults keep one definition (rule 14).
 */
internal fun seedMuscleGroupTargets(db: SupportSQLiteDatabase, nowMillis: Long) {
    MuscleGroup.entries.forEach { muscle ->
        db.execSQL(
            "INSERT OR IGNORE INTO muscle_group_targets (muscleGroup, weeklyTarget, updatedAt) " +
                "VALUES (?, ?, ?)",
            arrayOf(muscle.name, getDefaultTarget(muscle), nowMillis)
        )
    }
}

/**
 * `onCreate` only. `onOpen` was rejected: it would re-add rows a backup restore had just removed,
 * so targets would reappear on the next app start.
 */
internal object MuscleGroupTargetSeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        seedMuscleGroupTargets(db, System.currentTimeMillis())
    }
}
