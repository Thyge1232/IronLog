package com.example.mymenuapp.di

import com.example.mymenuapp.domain.ITimerManager
import com.example.mymenuapp.domain.TimerManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DomainModule {

    @Binds
    @Singleton
    abstract fun bindTimerManager(impl: TimerManager): ITimerManager
}