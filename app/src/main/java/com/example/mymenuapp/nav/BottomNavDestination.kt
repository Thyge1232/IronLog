package com.example.mymenuapp.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.reflect.KClass

sealed class BottomNavDestination(
    val route: Any,
    val graphClass: KClass<*>,
    val rootDestination: KClass<*>,
    val icon: ImageVector,
    val label: String
) {
    data object Ai : BottomNavDestination(
        route = Screen.AiExport(programId = -1L),
        graphClass = Screen.AiExport::class,
        rootDestination = Screen.AiExport::class,
        icon = Icons.Default.Build,
        label = "AI"
    )

    data object Library : BottomNavDestination(
        route = Screen.ExerciseLibrary(isSelectionMode = false),
        graphClass = Screen.ExerciseLibrary::class,
        rootDestination = Screen.ExerciseLibrary::class,
        icon = Icons.Default.Search,
        label = "LIBRARY"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        graphClass = Screen.Analytics::class,
        rootDestination = Screen.Analytics::class,
        icon = Icons.Default.Analytics,
        label = "ANALYTICS"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        graphClass = Screen.ProgramList::class,
        rootDestination = Screen.ProgramList::class,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        label = "PROGRAMS"
    )

    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        graphClass = Screen.WorkoutUnified::class,
        rootDestination = Screen.WorkoutUnified::class,
        icon = Icons.Default.FitnessCenter,
        label = "LOG"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Ai,
    BottomNavDestination.Analytics,
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Library


)