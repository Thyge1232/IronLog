package com.example.mymenuapp.nav

import kotlinx.serialization.Serializable

/**
 * Every destination in the app.
 *
 * `@Serializable` on the sealed class *and* on each subclass is what type-safe Compose
 * navigation reads to build and parse routes, so it is required even on the objects that carry
 * no arguments — dropping it there fails at navigation time, not at compile time.
 */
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
    data class AiExport(val programId: Long) : Screen()

    // SETTINGS
    @Serializable
    object Settings : Screen()

    // Reached from Settings' Data card
    @Serializable
    object Backup : Screen()
}
