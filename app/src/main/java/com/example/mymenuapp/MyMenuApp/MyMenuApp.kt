package com.example.mymenuapp

import android.app.Application
import android.util.Log
import com.example.mymenuapp.data.seed.DataSeeder
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class MyMenuApp : Application() {

    @Inject lateinit var dataSeeder: Lazy<DataSeeder>
    @Inject @Named("io_dispatcher") lateinit var ioDispatcher: CoroutineDispatcher

    override fun onCreate() {
        super.onCreate()

        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                dataSeeder.get().seedDatabaseIfEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Database seeding failed", e)
            }
        }
    }

    private companion object {
        const val TAG = "MyMenuApp"
    }
}
