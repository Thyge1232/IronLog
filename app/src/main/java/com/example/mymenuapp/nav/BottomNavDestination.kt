package com.example.mymenuapp.nav

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide

sealed class BottomNavDestination(
    val route: Any,
    val icon: ImageVector,
    val label: String
) {
    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        icon = Lucide.CalendarCheck,
        label = "Today"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        icon = Lucide.ClipboardList,
        label = "Program"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        icon = Lucide.Dumbbell,
        label = "Exercises"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        icon = Lucide.ChartColumn,
        label = "Progress"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Library,
    BottomNavDestination.Analytics
)
