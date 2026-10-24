package com.example.mymenuapp.nav

import kotlinx.serialization.Serializable

// Type-safe navigation needs @Serializable on the sealed class AND every subclass; without it
// navigation fails at runtime, not at compile time.
@Serializable
sealed class Screen {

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

    // ANALYTICS
    @Serializable
    object Analytics : Screen()

    // AI EXPORT — reached from Analytics, not from the bottom bar (AC3)
    @Serializable
    data class AiExport(
        val programId: Long,
        val weeks: Int = 0,
        val keyLiftIds: List<Long> = emptyList()
    ) : Screen()

    // SETTINGS
    @Serializable
    object Settings : Screen()

    // Reached from Settings' Data card
    @Serializable
    object Backup : Screen()
}
