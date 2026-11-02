package com.example.mymenuapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.mymenuapp.data.local.migrations.MIGRATION_10_11
import com.example.mymenuapp.data.local.migrations.MIGRATION_11_12
import com.example.mymenuapp.data.local.migrations.MIGRATION_12_13
import com.example.mymenuapp.data.local.migrations.MIGRATION_13_14
import com.example.mymenuapp.data.local.migrations.MIGRATION_14_15
import com.example.mymenuapp.data.local.migrations.MIGRATION_15_16
import com.example.mymenuapp.data.local.migrations.MIGRATION_16_17
import com.example.mymenuapp.data.local.migrations.MIGRATION_17_18
import com.example.mymenuapp.data.local.migrations.MIGRATION_18_19
import com.example.mymenuapp.data.local.migrations.MIGRATION_19_20
import com.example.mymenuapp.data.local.migrations.MIGRATION_20_21
import com.example.mymenuapp.data.local.migrations.MIGRATION_21_22
import com.example.mymenuapp.data.local.migrations.MIGRATION_22_23
import com.example.mymenuapp.data.local.migrations.MIGRATION_23_24
import com.example.mymenuapp.data.local.migrations.MIGRATION_24_25
import com.example.mymenuapp.data.local.migrations.MIGRATION_25_26
import com.example.mymenuapp.data.local.migrations.MIGRATION_26_27
import com.example.mymenuapp.data.local.migrations.MIGRATION_27_28
import com.example.mymenuapp.data.local.migrations.MIGRATION_28_29
import com.example.mymenuapp.data.local.migrations.MIGRATION_29_30
import com.example.mymenuapp.data.local.migrations.MIGRATION_30_31
import com.example.mymenuapp.data.local.migrations.MIGRATION_31_32
import com.example.mymenuapp.data.local.migrations.MIGRATION_32_33
import com.example.mymenuapp.data.local.migrations.MIGRATION_33_34
import com.example.mymenuapp.data.local.migrations.MIGRATION_34_35
import com.example.mymenuapp.data.local.migrations.MIGRATION_35_36
import com.example.mymenuapp.data.local.migrations.MIGRATION_36_37
import com.example.mymenuapp.data.local.migrations.MIGRATION_37_38
import com.example.mymenuapp.data.local.migrations.MIGRATION_38_39
import com.example.mymenuapp.data.local.migrations.MIGRATION_39_40
import com.example.mymenuapp.data.local.migrations.MIGRATION_40_41
import com.example.mymenuapp.data.local.migrations.MIGRATION_41_42
import com.example.mymenuapp.data.local.migrations.MIGRATION_42_43
import com.example.mymenuapp.data.local.migrations.MIGRATION_43_44
import com.example.mymenuapp.data.local.migrations.MIGRATION_44_45
import com.example.mymenuapp.data.local.migrations.MIGRATION_7_8
import com.example.mymenuapp.data.local.migrations.MIGRATION_8_9
import com.example.mymenuapp.data.local.migrations.MIGRATION_9_10
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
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
    ],
    version = 45,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun programDao(): ProgramDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun muscleGroupTargetDao(): MuscleGroupTargetDao
    abstract fun backupDao(): BackupDao

    companion object {
        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
            MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
            MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
            MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
            MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28,
            MIGRATION_28_29, MIGRATION_29_30, MIGRATION_30_31, MIGRATION_31_32,
            MIGRATION_32_33, MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36,
            MIGRATION_36_37, MIGRATION_37_38, MIGRATION_38_39, MIGRATION_39_40, MIGRATION_40_41, MIGRATION_41_42, MIGRATION_42_43, MIGRATION_43_44, MIGRATION_44_45
        )
    }
}
