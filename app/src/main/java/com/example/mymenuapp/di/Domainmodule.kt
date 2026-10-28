package com.example.mymenuapp.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // Ingen manuelle providers her — Hilt klarer konstruktør-injektion.
}