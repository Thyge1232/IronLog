package com.example.mymenuapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.rememberNavController
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.nav.IronLogScaffold
import com.example.mymenuapp.ui.theme.IronLogTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var db: AppDatabase

    @Inject
    lateinit var userPrefsRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // AC10: read here rather than inside IronLogTheme so the theme stays a pure
            // function of its argument — which is what keeps @Preview and any future
            // screenshot test able to ask for a specific scheme.
            //
            // SYSTEM is the initial value as well as the default: the first frame is drawn
            // before DataStore answers, and starting on the system's choice means a lifter who
            // never touched the setting sees no flash at all.
            val mode by userPrefsRepository.userPreferencesFlow
                .map { it.themeMode }
                .collectAsState(initial = ThemeMode.SYSTEM)

            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            IronLogTheme(darkTheme = dark) {
                val navController = rememberNavController()
                IronLogScaffold(navController = navController)
            }
        }
    }
}
