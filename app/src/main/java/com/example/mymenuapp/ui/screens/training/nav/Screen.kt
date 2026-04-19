package com.example.mymenuapp.ui.screens.training.nav

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable object Home : Screen()
    @Serializable object Settings : Screen()

    // LOG
    @Serializable object WorkoutUnified : Screen()


    @Serializable object ProgramList : Screen()

    // RETTET: Fra object til data class
    @Serializable data class ProgramOverview(val programId: Long) : Screen()

    @Serializable data class ExerciseLibrary(val isSelectionMode: Boolean) : Screen()
    @Serializable data class EditExercise(val exerciseId: Long) : Screen()
    @Serializable data class AiExport(val programId: Long) : Screen()

    @Serializable object Analytics : Screen()

    @Serializable object More  : Screen()

}