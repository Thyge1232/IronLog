package com.example.mymenuapp.ui.screens.training.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.reflect.KClass

sealed class BottomNavDestination(
    val route: Any,                     // Destination / Graph der navigeres til
    val graphClass: KClass<*>,          // Bruges til at tjekke om vi er i denne fane (selected)
    val rootDestination: KClass<*>,     // Bruges til at tjekke om vi er på startskærmen (root)
    val icon: ImageVector,
    val label: String
) {
    data object Log : BottomNavDestination(
        route = Screen.WorkoutUnified,
        graphClass = Screen.WorkoutUnified::class,
        rootDestination = Screen.WorkoutUnified::class,
        icon = Icons.Default.FitnessCenter,
        label = "LOG"
    )

    data object Programs : BottomNavDestination(
        route = Screen.ProgramList,
        graphClass = Screen.ProgramList::class,
        rootDestination = Screen.ProgramList::class,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        label = "PROGRAMS"
    )

    data object Analytics : BottomNavDestination(
        route = Screen.Analytics,
        graphClass = Screen.Analytics::class,
        rootDestination = Screen.Analytics::class,
        icon = Icons.Default.Analytics,
        label = "ANALYTICS"
    )

    data object More : BottomNavDestination(
        route = Screen.More ,
        graphClass = Screen.More ::class,
        rootDestination = Screen.More::class,
        icon = Icons.Default.MoreHoriz,
        label = "MORE"
    )
}

val bottomNavItems = listOf(
    BottomNavDestination.Log,
    BottomNavDestination.Programs,
    BottomNavDestination.Analytics,
    BottomNavDestination.More
)