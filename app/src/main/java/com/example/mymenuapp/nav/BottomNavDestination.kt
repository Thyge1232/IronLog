package com.example.mymenuapp.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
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
    data object Ai : BottomNavDestination(
        route = Screen.AiExport(programId = -1L),
        graphClass = Screen.AiExport::class,
        rootDestination = Screen.AiExport::class,
        selectedIcon = Icons.Filled.Memory,
        unselectedIcon = Icons.Outlined.Memory,
        label = "AI"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        graphClass = Screen.Analytics::class,
        rootDestination = Screen.Analytics::class,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        label = "ANALYTICS"
    )

    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        graphClass = Screen.WorkoutUnified::class,
        rootDestination = Screen.WorkoutUnified::class,
        selectedIcon = Icons.Filled.EditCalendar,
        unselectedIcon = Icons.Outlined.EditCalendar,
        label = "LOG"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        graphClass = Screen.ProgramList::class,
        rootDestination = Screen.ProgramList::class,
        selectedIcon = Icons.Filled.CalendarViewWeek,
        unselectedIcon = Icons.Outlined.CalendarViewWeek,
        label = "PROGRAMS"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        graphClass = Screen.ExerciseLibrary::class,
        rootDestination = Screen.ExerciseLibrary::class,
        selectedIcon = Icons.Filled.Layers,
        unselectedIcon = Icons.Outlined.Layers,
        label = "LIBRARY"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Ai,
    BottomNavDestination.Analytics,
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Library
)