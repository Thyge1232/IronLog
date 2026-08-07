package com.example.mymenuapp.di

import android.os.SystemClock
import com.example.mymenuapp.domain.TimeSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TimeSourceModule {

    @Provides
    @Singleton
    fun provideTimeSource(): TimeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
        override fun wallClockMs(): Long = System.currentTimeMillis()
    }
}
