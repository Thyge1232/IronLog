package com.example.mymenuapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.mymenuapp.data.local.migrations.MIGRATION_10_11
import com.example.mymenuapp.data.local.migrations.MIGRATION_11_12
import com.example.mymenuapp.data.local.migrations.MIGRATION_12_13
import com.example.mymenuapp.data.local.migrations.MIGRATION_7_8
import com.example.mymenuapp.data.local.migrations.MIGRATION_8_9
import com.example.mymenuapp.data.local.migrations.MIGRATION_9_10
import com.example.mymenuapp.data.models.DeloadModifier
import com.example.mymenuapp.data.models.DeloadSuggestion
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.RpeTrend
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate

@Database(
    entities = [
        PlannedWorkout::class,
        PlannedExercise::class,
        SetInput::class,
        Exercise::class,
        ProgramTemplate::class,
        WorkoutDayTemplate::class,
        ExerciseSlot::class,
        MuscleGroupTarget::class,
        RpeTrend::class,                // 🆕
        DeloadSuggestion::class,        // 🆕
        DeloadModifier::class           // 🆕
    ],
    version = 14,
    exportSchema = true,
// Skema eksporteres til app/schemas/ — commit denne fil til git
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun programDao(): ProgramDao
    abstract fun mockDataDao(): MockDataDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun muscleGroupTargetDao(): MuscleGroupTargetDao
    abstract fun periodizationDao(): PeriodizationDao




    // AppDatabase.kt companion object
    companion object {
        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13
        )
    }


}