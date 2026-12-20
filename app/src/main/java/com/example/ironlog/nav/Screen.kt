package com.example.ironlog.nav

import kotlinx.serialization.Serializable

// Type-safe navigation needs @Serializable on the sealed class AND every subclass; without it navigation fails at runtime, not at compile time.
@Serializable
sealed class Screen {

    @Serializable
    object WorkoutUnified : Screen()

    @Serializable
    object ProgramList : Screen()

    @Serializable
    data class ProgramOverview(val programId: Long) : Screen()

    @Serializable
    data class ExerciseLibrary(val isSelectionMode: Boolean) : Screen()

    @Serializable
    data class EditExercise(val exerciseId: Long) : Screen()

    @Serializable
    object Analytics : Screen()

    // AI export is reached from Analytics, not from the bottom bar.
    @Serializable
    data class AiExport(
        val programId: Long,
        // ISO dates from the Progress chip; the export opens on exactly this span.
        val fromDate: String? = null,
        val toDate: String? = null,
        val keyLiftIds: List<Long> = emptyList()
    ) : Screen()

    @Serializable
    object Settings : Screen()

    // Reached from Settings' Data card.
    @Serializable
    object Backup : Screen()
}
