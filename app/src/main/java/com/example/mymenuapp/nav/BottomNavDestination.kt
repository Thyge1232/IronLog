package com.example.mymenuapp.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide

sealed class BottomNavDestination(
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
) {
    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        selectedIcon = Icons.Filled.EventAvailable,
        unselectedIcon = Icons.Outlined.EventAvailable,
        label = "Today"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        selectedIcon = Icons.AutoMirrored.Filled.ListAlt,
        unselectedIcon = Icons.AutoMirrored.Outlined.ListAlt,
        label = "Program"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Lucide.Dumbbell,
        label = "Exercises"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        label = "Progress"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Library,
    BottomNavDestination.Analytics
)
