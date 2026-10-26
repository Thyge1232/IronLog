package com.example.mymenuapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            // AC10: read here so IronLogTheme stays a pure function of its argument,
            // keeping @Preview and screenshot tests able to pick a scheme; SYSTEM
            // avoids a flash before DataStore answers.
            val mode by userPrefsRepository.userPreferencesFlow
                .map { it.themeMode }
                .collectAsState(initial = ThemeMode.SYSTEM)

            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // SystemBarStyle.auto only reads the system night mode, but the Theme setting can
            // override it, so the bar icons must follow [dark]. enableEdgeToEdge is safe to call
            // again and keeps a transparent nav bar without the platform contrast scrim.
            SideEffect {
                val barStyle = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            IronLogTheme(darkTheme = dark) {
                val navController = rememberNavController()
                IronLogScaffold(navController = navController)
            }
        }
    }
}
