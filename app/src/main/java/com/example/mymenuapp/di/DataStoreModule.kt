package com.example.mymenuapp.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.mymenuapp.data.repository.dataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    /**
     * Resolves the `Context.dataStore` delegate once, here, so consumers can depend on
     * the [DataStore] itself rather than on a Context. That keeps them unit-testable:
     * a plain `DataStore<Preferences>` is trivial to fake, whereas deriving one from a
     * mocked Context requires a real Android runtime.
     */
    @Provides
    @Singleton
    fun provideUserPreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.dataStore
}
