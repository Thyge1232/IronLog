package com.example.mymenuapp.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // Ingen manuel provider for MockDataRepository – Hilt klarer det via @Inject constructor
}