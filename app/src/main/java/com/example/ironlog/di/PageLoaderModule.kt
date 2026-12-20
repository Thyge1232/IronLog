package com.example.ironlog.di

import com.example.ironlog.ui.screens.training.log.DefaultWorkoutPageLoader
import com.example.ironlog.ui.screens.training.log.WorkoutPageLoader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// Deliberately unscoped: the loader's caches live exactly as long as the screen that injects it, so a @Singleton would keep page templates alive across every screen teardown.
@Module
@InstallIn(SingletonComponent::class)
abstract class PageLoaderModule {

    @Binds
    abstract fun bindWorkoutPageLoader(impl: DefaultWorkoutPageLoader): WorkoutPageLoader
}
