package com.example.mymenuapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.ui.screens.training.nav.IronLogScaffold // NY import
import com.example.mymenuapp.ui.theme.IronLogTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IronLogTheme {
                val navController = rememberNavController()
                IronLogScaffold(navController = navController) // NY scaffold
            }
        }
    }
}