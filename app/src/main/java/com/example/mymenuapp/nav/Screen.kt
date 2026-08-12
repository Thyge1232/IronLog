// ERSTAT HELE FILEN MED:
package com.example.mymenuapp.nav

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable
    object Backup : Screen()   // ← tilføj


    // LOG
    @Serializable
    object WorkoutUnified : Screen()

    // PROGRAMS
    @Serializable
    object ProgramList : Screen()
    @Serializable
    data class ProgramOverview(val programId: Long) : Screen()

    // LIBRARY & EDIT
    @Serializable
    data class ExerciseLibrary(val isSelectionMode: Boolean) : Screen()
    @Serializable
    data class EditExercise(val exerciseId: Long) : Screen()

    // AI EXPORT
    @Serializable
    data class AiExport(val programId: Long) : Screen()

    // ANALYTICS
    @Serializable
    object Analytics : Screen()

    // SETTINGS
    @Serializable
    object Settings : Screen()
}

