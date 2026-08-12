package com.example.mymenuapp.di

import com.example.mymenuapp.ui.screens.training.log.DefaultWorkoutPageLoader
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageLoader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds the real page loader.
 *
 * Deliberately unscoped. `WorkoutSessionViewModel` injects one and holds it for its lifetime, so
 * the loader's caches live exactly as long as the screen does — which is what they did as private
 * ViewModel fields. A `@Singleton` here would keep one lifter's page templates alive across every
 * screen teardown for no benefit.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PageLoaderModule {

    @Binds
    abstract fun bindWorkoutPageLoader(impl: DefaultWorkoutPageLoader): WorkoutPageLoader
}
