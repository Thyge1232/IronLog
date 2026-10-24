package com.example.mymenuapp.nav

import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.reflect.KClass

sealed class BottomNavDestination(
    val route: Any,
    val graphClass: KClass<*>,
    val rootDestination: KClass<*>,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
) {
    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        graphClass = Screen.WorkoutUnified::class,
        rootDestination = Screen.WorkoutUnified::class,
        selectedIcon = Lucide.CalendarCheck,
        unselectedIcon = Lucide.CalendarCheck,
        label = "Today"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        graphClass = Screen.ProgramList::class,
        rootDestination = Screen.ProgramList::class,
        selectedIcon = Lucide.List,
        unselectedIcon = Lucide.List,
        label = "Program"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        graphClass = Screen.ExerciseLibrary::class,
        rootDestination = Screen.ExerciseLibrary::class,
        selectedIcon = Lucide.Dumbbell,
        unselectedIcon = Lucide.Dumbbell,
        label = "Exercises"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        graphClass = Screen.Analytics::class,
        rootDestination = Screen.Analytics::class,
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