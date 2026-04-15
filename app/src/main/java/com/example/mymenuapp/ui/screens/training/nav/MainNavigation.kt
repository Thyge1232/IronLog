package com.example.mymenuapp.ui.screens.training.nav

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed class DrawerDestination(
    val name: String,
    val route: Screen,
    val icon: ImageVector
) {
    data object Home : DrawerDestination(name = "Home", route = Screen.Home, icon = Icons.Default.Home)

    data object UnifiedLog : DrawerDestination(
        name = "Unified Log (Beta)",
        route = Screen.WorkoutUnified(LocalDate.now().toString(), dayId = null), // Nu er dette en gyldig 'Screen'
        icon = Icons.Default.FitnessCenter
    )

    data object Programs : DrawerDestination(name = "Program Library", route = Screen.ProgramList, icon = Icons.Default.FitnessCenter)
    data object Analytics : DrawerDestination(name = "Analytics", route = Screen.Analytics, icon = Icons.Default.Analytics)
    data object Library : DrawerDestination(name = "Exercise Library", route = Screen.ExerciseLibrary(isSelectionMode = false), icon = Icons.Default.Search)
    data object Settings : DrawerDestination(name = "Settings", route = Screen.Settings, icon = Icons.Default.Settings)
    data object AiExport : DrawerDestination(name = "AI Export", route = Screen.AiExport(programId = -1L), icon = Icons.Default.Settings)
}

val mainDrawerItems = listOf(
    DrawerDestination.Home,
    DrawerDestination.UnifiedLog,
    DrawerDestination.Programs,
    DrawerDestination.Analytics,
    DrawerDestination.Library,
    DrawerDestination.Settings,
    DrawerDestination.AiExport
)

@SuppressLint("RestrictedApi")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IronLogNavigationWrapper(navController: NavHostController) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "IRON LOG",
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                mainDrawerItems.forEach { item ->
                    val isSelected = currentDestination?.hierarchy?.any {
                        it.hasRoute(item.route::class)
                    } == true

                    NavigationDrawerItem(
                        label = { Text(item.name) },
                        selected = isSelected,
                        icon = { Icon(item.icon, contentDescription = item.name) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                // Sørg for at vi kun navigerer hvis vi ikke allerede er der
                                if (!isSelected) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("IronLog") },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    }
                )
            }
        ) { innerPadding ->
            TrainingProgramNavHost(
                navController = navController,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}