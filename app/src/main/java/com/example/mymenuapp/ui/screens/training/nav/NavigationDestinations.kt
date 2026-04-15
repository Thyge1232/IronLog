package com.example.mymenuapp.ui.screens.training.nav

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable object Home : Screen()
    @Serializable object Settings : Screen()

    // Unified Log (Vores nye SOTA skærm)
    @Serializable
    data class WorkoutUnified(
        val date: String,
        val dayId: Long? = null // 👈 Dette ID er nøglen til importen!
    ): Screen()

    // Gamle/Eksisterende ruter
    @Serializable object ProgramList : Screen()
    @Serializable data class WorkoutDayList(val programId: Long) : Screen()

    @Serializable object ProgramCreation : Screen()
    @Serializable data class ProgramOverview(val programId: Long = -1L) : Screen()

    @Serializable data class ExerciseLibrary(val isSelectionMode: Boolean) : Screen()
    @Serializable data class EditExercise(val exerciseId: Long) : Screen()

    @Serializable data class AiExport(val programId: Long) : Screen()

    @Serializable object Analytics : Screen()
}