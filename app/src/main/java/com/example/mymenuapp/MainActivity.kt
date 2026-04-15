package com.example.mymenuapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.ui.screens.training.nav.IronLogNavigationWrapper
import com.example.mymenuapp.ui.theme.IronLogTheme // VIGTIGT: Importer dit eget tema
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Vi bruger nu DIT tema. Den skifter automatisk mellem Light/Dark
            // baseret på telefonens indstillinger.
            // (Senere kan du tilføje en ViewModel her for at lade brugeren
            // override det manuelt inde fra appen).
            IronLogTheme {
                val navController = rememberNavController()
                IronLogNavigationWrapper(navController = navController)
            }
        }
    }
}