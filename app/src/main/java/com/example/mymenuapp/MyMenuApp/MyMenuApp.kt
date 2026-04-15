package com.example.mymenuapp

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import com.example.mymenuapp.data.seed.DataSeeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MyMenuApp : Application() {

    @Inject lateinit var dataSeeder: DataSeeder

    override fun onCreate() {
        super.onCreate()

        CoroutineScope(Dispatchers.IO).launch {
            dataSeeder.seedDatabaseIfEmpty()
        }
    }
}