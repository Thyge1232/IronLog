package com.example.mymenuapp.data.backup

/** Gives every `id = 0` row its own sequential id; a free session's 0/0 sentinels stay 0. */
internal fun BackupPayload.withZeroIdsNormalized(): BackupPayload {
    val exerciseIds = exercises.map { it.id }.sequentialIds()
    val programIds = programs.map { it.id }.sequentialIds()
    val dayIds = days.map { it.id }.sequentialIds()
    val slotIds = slots.map { it.id }.sequentialIds()
    val workoutIds = workouts.map { it.id }.sequentialIds()
    val plannedExerciseIds = plannedExercises.map { it.id }.sequentialIds()
    val setIds = sets.map { it.id }.sequentialIds()

    if (listOfNotNull(
            exerciseIds, programIds, dayIds, slotIds, workoutIds, plannedExerciseIds, setIds
        ).isEmpty()
    ) {
        return this
    }

    val firstExerciseId = exercises.map { it.id }.zeroReplacement()
    val firstProgramId = programs.map { it.id }.zeroReplacement()
    val firstDayId = days.map { it.id }.zeroReplacement()
    val firstWorkoutId = workouts.map { it.id }.zeroReplacement()
    val firstPlannedExerciseId = plannedExercises.map { it.id }.zeroReplacement()

    return copy(
        exercises = exercises.mapIndexed { i, row ->
            row.copy(id = row.id.renumbered(exerciseIds, i))
        },
        programs = programs.mapIndexed { i, row ->
            row.copy(id = row.id.renumbered(programIds, i))
        },
        days = days.mapIndexed { i, row ->
            row.copy(
                id = row.id.renumbered(dayIds, i),
                programId = row.programId.redirect(0L, firstProgramId)
            )
        },
        slots = slots.mapIndexed { i, row ->
            row.copy(
                id = row.id.renumbered(slotIds, i),
                workoutDayId = row.workoutDayId.redirect(0L, firstDayId),
                exerciseId = row.exerciseId.redirect(0L, firstExerciseId)
            )
        },
        workouts = workouts.mapIndexed { i, row ->
            val isFreeSession = row.dayId == 0L && row.dayType == null
            row.copy(
                id = row.id.renumbered(workoutIds, i),
                programId = if (isFreeSession) row.programId else row.programId.redirect(0L, firstProgramId),
                dayId = if (isFreeSession) 0L else row.dayId.redirect(0L, firstDayId)
            )
        },
        plannedExercises = plannedExercises.mapIndexed { i, row ->
            row.copy(
                id = row.id.renumbered(plannedExerciseIds, i),
                workoutId = row.workoutId.redirect(0L, firstWorkoutId),
                exerciseId = row.exerciseId.redirect(0L, firstExerciseId)
            )
        },
        sets = sets.mapIndexed { i, row ->
            row.copy(
                id = row.id.renumbered(setIds, i),
                plannedExerciseId = row.plannedExerciseId.redirect(0L, firstPlannedExerciseId)
            )
        },
        preferences = preferences.copy(
            favoriteExerciseIds = preferences.favoriteExerciseIds
                .map { it.redirect(0L, firstExerciseId) },
            pinnedKeyLiftIds = preferences.pinnedKeyLiftIds
                ?.map { it.redirect(0L, firstExerciseId) },
            aiSelectedExercises = preferences.aiSelectedExercises
                ?.map { it.redirect(0L, firstExerciseId) },
            exerciseRestSeconds = preferences.exerciseRestSeconds
                ?.mapKeys { (id, _) -> id.redirect(0L, firstExerciseId) }
        )
    )
}

/** Each `0` gets the next free id after the list's current maximum, in list order. */
private fun List<Long>.sequentialIds(): List<Long>? {
    if (none { it == 0L }) return null
    var next = (maxOrNull() ?: 0L) + 1L
    return map { id -> if (id == 0L) next++ else id }
}

/** The id the first `id = 0` row takes, or null when there is no such row. */
private fun List<Long>.zeroReplacement(): Long? =
    if (none { it == 0L }) null else (maxOrNull() ?: 0L) + 1L

private fun Long.renumbered(ids: List<Long>?, index: Int): Long = ids?.get(index) ?: this

/** Points a foreign column at [to] when it currently holds [from]; a null [to] leaves it alone. */
private fun Long.redirect(from: Long, to: Long?): Long =
    if (to != null && this == from) to else this
