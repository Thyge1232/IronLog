package com.example.mymenuapp.nav

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingUp

sealed class BottomNavDestination(
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
) {
    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        selectedIcon = Lucide.CalendarCheck,
        unselectedIcon = Lucide.CalendarCheck,
        label = "Today"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        selectedIcon = Lucide.List,
        unselectedIcon = Lucide.List,
        label = "Program"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        selectedIcon = Lucide.Dumbbell,
        unselectedIcon = Lucide.Dumbbell,
        label = "Exercises"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        selectedIcon = Lucide.TrendingUp,
        unselectedIcon = Lucide.TrendingUp,
        label = "Progress"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Library,
    BottomNavDestination.Analytics
)
