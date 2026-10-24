package com.example.mymenuapp.di

import android.content.Context
import androidx.room.Room
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.MockDataDao
import com.example.mymenuapp.data.local.MuscleGroupTargetDao
import com.example.mymenuapp.data.local.MuscleGroupTargetSeedCallback
import com.example.mymenuapp.domain.ProgressionStrategy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /** Also read by `MuscleGroupTargetSeedTest`, which builds the database this function builds. */
    const val DATABASE_NAME = "ironlog_database.db"

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DATABASE_NAME
        )
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            // Fresh installs only. An existing database keeps whatever it has: the one that
            // exists already holds all eleven rows, so a migration would write nothing.
            .addCallback(MuscleGroupTargetSeedCallback)
            .build()
    }
    @Provides
    @Singleton
    fun provideWorkoutDao(database: AppDatabase) = database.workoutDao()

    @Provides
    @Singleton
    fun provideExerciseDao(database: AppDatabase) = database.exerciseDao()

    @Provides
    @Singleton
    fun provideProgramDao(database: AppDatabase) = database.programDao()
    @Provides
    @Singleton
    fun provideMockDataDao(database: AppDatabase): MockDataDao = database.mockDataDao()

    @Provides
    @Singleton
    fun provideAnalyticsDao(database: AppDatabase) = database.analyticsDao()

    @Provides
    @Singleton
    fun provideMuscleGroupTargetDao(database: AppDatabase): MuscleGroupTargetDao =
        database.muscleGroupTargetDao()


    @Provides
    @Singleton
    @Named("ironlog_json")
    fun provideJsonParser(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true // SSOT: Eksplicitte defaults forhindrer version-drift
        serializersModule = SerializersModule {
            polymorphic(ProgressionStrategy::class) {
                subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
                subclass(
                    ProgressionStrategy.DoubleProgression::class,
                    ProgressionStrategy.DoubleProgression.serializer()
                )
            }
        }
    }


}







