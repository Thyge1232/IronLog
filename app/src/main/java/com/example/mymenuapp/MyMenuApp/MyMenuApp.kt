package com.example.mymenuapp

import android.app.Application
import com.example.mymenuapp.data.seed.DataSeeder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

@HiltAndroidApp
class MyMenuApp : Application() {

    @Inject lateinit var dataSeeder: DataSeeder
    @Inject @Named("io_dispatcher") lateinit var ioDispatcher: CoroutineDispatcher

    override fun onCreate() {
        super.onCreate()

        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            dataSeeder.seedDatabaseIfEmpty()
        }
    }
}
