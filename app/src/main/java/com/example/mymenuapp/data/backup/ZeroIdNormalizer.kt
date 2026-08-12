package com.example.mymenuapp.data.backup

/**
 * Gives every row stored with `id = 0` a real id before a restore inserts it, and rewrites
 * everything that pointed at the old zero.
 *
 * **The bug this exists to stop (AC8).** Every entity in a backup has
 * `@PrimaryKey(autoGenerate = true)`, and Room reads a value of 0 as "not set" — it binds
 * NULL and lets SQLite pick the rowid. A row that genuinely *is* id 0 therefore cannot
 * round-trip: it lands somewhere else, and every `exerciseId = 0` / `workoutId = 0` in the
 * same payload is left pointing at nothing. Silently. The restore reports success.
 *
 * Where it lands is not even stable. On 2026-08-12 the same file was restored twice from the
 * same build and behaved differently each time:
 *
 * - first restore: the table had just been cleared and `sqlite_sequence` was low, so the row
 *   took rowid 1 — and the real row with id 1, arriving moments later under
 *   `OnConflictStrategy.REPLACE`, overwrote it. Row lost.
 * - second restore: `sqlite_sequence` still held 158 from the first, so the same row became
 *   id 159 and survived as a duplicate of the exercise it was a tombstone for.
 *
 * One input, one binary, two outcomes, neither correct. That is what makes this worth fixing
 * in code rather than repairing in the file: the file was repaired once and the next restore
 * would have reintroduced it.
 *
 * **Why renumber rather than preserve the zero.** An `autoGenerate` column never produces 0,
 * so no id-0 row can have been created by the app in the first place; it is damage, most
 * likely from an earlier restore. Renumbering normalises it. Preserving it would mean
 * bypassing Room's insert path for every entity to keep a value that is itself the anomaly.
 *
 * Pure and total — no database, no Room, no I/O — so the whole thing is unit-testable, which
 * is the second reason it lives here rather than inside [BackupPayload]'s consumer.
 */
internal fun BackupPayload.withZeroIdsNormalized(): BackupPayload {
    // Order does not matter: each list's new id is derived from its own maximum, and the
    // reference rewrites below only ever touch a foreign column, never a primary key.
    val newExerciseId = nextIdIfZeroPresent(exercises.map { it.id })
    val newProgramId = nextIdIfZeroPresent(programs.map { it.id })
    val newDayId = nextIdIfZeroPresent(days.map { it.id })
    val newSlotId = nextIdIfZeroPresent(slots.map { it.id })
    val newWorkoutId = nextIdIfZeroPresent(workouts.map { it.id })
    val newPlannedExerciseId = nextIdIfZeroPresent(plannedExercises.map { it.id })
    val newSetId = nextIdIfZeroPresent(sets.map { it.id })

    if (listOfNotNull(
            newExerciseId, newProgramId, newDayId, newSlotId,
            newWorkoutId, newPlannedExerciseId, newSetId
        ).isEmpty()
    ) {
        return this
    }

    return copy(
        exercises = exercises.map { if (it.id == 0L && newExerciseId != null) it.copy(id = newExerciseId) else it },
        programs = programs.map { if (it.id == 0L && newProgramId != null) it.copy(id = newProgramId) else it },
        days = days.map {
            it.copy(
                id = if (it.id == 0L && newDayId != null) newDayId else it.id,
                programId = it.programId.redirect(0L, newProgramId)
            )
        },
        slots = slots.map {
            it.copy(
                id = if (it.id == 0L && newSlotId != null) newSlotId else it.id,
                workoutDayId = it.workoutDayId.redirect(0L, newDayId),
                exerciseId = it.exerciseId.redirect(0L, newExerciseId)
            )
        },
        workouts = workouts.map {
            it.copy(
                id = if (it.id == 0L && newWorkoutId != null) newWorkoutId else it.id,
                programId = it.programId.redirect(0L, newProgramId),
                dayId = it.dayId.redirect(0L, newDayId)
            )
        },
        plannedExercises = plannedExercises.map {
            it.copy(
                id = if (it.id == 0L && newPlannedExerciseId != null) newPlannedExerciseId else it.id,
                workoutId = it.workoutId.redirect(0L, newWorkoutId),
                exerciseId = it.exerciseId.redirect(0L, newExerciseId)
            )
        },
        sets = sets.map {
            it.copy(
                id = if (it.id == 0L && newSetId != null) newSetId else it.id,
                plannedExerciseId = it.plannedExerciseId.redirect(0L, newPlannedExerciseId)
            )
        }
    )
}

/**
 * The id an id-0 row should take, or null when the list holds no such row.
 *
 * `max + 1` rather than "first free": ids in this app are dense and monotonic, so scanning for
 * a gap would only add a way to be wrong. An empty list cannot contain a zero, so the
 * `maxOrNull` fallback is unreachable rather than a real default.
 */
private fun nextIdIfZeroPresent(ids: List<Long>): Long? =
    if (ids.none { it == 0L }) null else (ids.maxOrNull() ?: 0L) + 1L

/**
 * Points a foreign column at [to] when it currently holds [from].
 *
 * A null [to] means the referenced list had no id-0 row, so a column holding 0 here is a
 * reference that was already dangling before this restore. It is left exactly as it is:
 * repairing it would be inventing a parent, which is a different decision from the one this
 * function is allowed to make.
 */
private fun Long.redirect(from: Long, to: Long?): Long =
    if (to != null && this == from) to else this
