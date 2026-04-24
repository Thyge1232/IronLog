package com.example.mymenuapp.di

import android.content.Context
import androidx.room.Room
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.MockDataDao
import com.example.mymenuapp.data.local.MuscleGroupTargetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "ironlog_database.db" // Filnavnet på din database
        )
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            //.fallbackToDestructiveMigration()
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
    fun providePeriodizationDao(database: AppDatabase) = database.periodizationDao()
}







