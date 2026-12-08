package com.example.mymenuapp.data.backup

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** AC8: a row stored with `id = 0` used to disappear on restore, and take every reference with it. */
class ZeroIdNormalizerTest {

    // ── The incident, reproduced ────────────────────────────────────────────────

    /** The 2026-08-12 case: a soft-deleted exercise at id 0, with history pointing at it. */
    @Test
    fun `an id-0 exercise keeps its history instead of losing it`() {
        val payload = BackupPayload(
            exercises = listOf(
                exercise(0L, "Daisy Chain Triceps", deleted = true),
                exercise(1L, "Bench Press"),
                exercise(129L, "Daisy Chain Triceps")
            ),
            plannedExercises = listOf(plannedExercise(id = 900L, exerciseId = 0L)),
            slots = listOf(slot(id = 4422L, exerciseId = 0L))
        )

        val fixed = payload.withZeroIdsNormalized()

        val moved = fixed.exercises.single { it.name == "Daisy Chain Triceps" && it.isDeleted }
        assertEquals("should take max + 1, not overwrite anything", 130L, moved.id)
        assertEquals("the reference must follow", 130L, fixed.plannedExercises.single().exerciseId)
        assertEquals("the slot's reference must follow too", 130L, fixed.slots.single().exerciseId)

        assertEquals("no row may be lost", 3, fixed.exercises.size)
        assertTrue("the real id 1 must survive untouched", fixed.exercises.any { it.id == 1L })
        assertTrue("the live duplicate must survive untouched", fixed.exercises.any { it.id == 129L })
    }

    /** Room binds NULL for an id 0; unique ids are what remove the REPLACE collision. */
    @Test
    fun `the renumbered row cannot collide with an existing one`() {
        val payload = BackupPayload(
            exercises = listOf(exercise(0L, "tombstone"), exercise(1L, "real"))
        )

        val ids = payload.withZeroIdsNormalized().exercises.map { it.id }

        assertEquals("ids must be unique after normalising", ids.size, ids.toSet().size)
        assertTrue("nothing may be left at 0", ids.none { it == 0L })
    }

    // K3:DATA-17
    @Test
    fun `two id-0 rows take sequential ids instead of sharing one`() {
        val payload = BackupPayload(
            exercises = listOf(exercise(0L, "first"), exercise(0L, "second"), exercise(7L, "real"))
        )

        val ids = payload.withZeroIdsNormalized().exercises.map { it.id }

        assertEquals(listOf(8L, 9L, 7L), ids)
    }

    /** Free sessions are stored with both foreign columns at 0; that is a sentinel, not an id. */
    @Test
    fun `a free session keeps its 0 program and day sentinel`() {
        val payload = BackupPayload(
            programs = listOf(program(0L), program(4L)),
            days = listOf(day(id = 0L, programId = 0L), day(id = 7L, programId = 4L)),
            workouts = listOf(workout(id = 0L, programId = 0L, dayId = 0L))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals(0L, fixed.workouts.single().programId)
        assertEquals(0L, fixed.workouts.single().dayId)
        assertEquals("a real day still follows its id-0 program", 5L, fixed.days.first { it.id == 8L }.programId)
    }

    @Test
    fun `preference ids pointing at a renumbered exercise follow it`() {
        val payload = BackupPayload(
            exercises = listOf(exercise(0L, "tombstone"), exercise(3L, "real")),
            preferences = PreferencesSnapshot(
                favoriteExerciseIds = listOf(0L, 3L),
                pinnedKeyLiftIds = listOf(0L),
                aiSelectedExercises = listOf(0L, 9L),
                exerciseRestSeconds = mapOf(0L to 120, 9L to 90)
            )
        )

        val fixed = payload.withZeroIdsNormalized().preferences

        assertEquals(listOf(4L, 3L), fixed.favoriteExerciseIds)
        assertEquals(listOf(4L), fixed.pinnedKeyLiftIds)
        assertEquals(listOf(4L, 9L), fixed.aiSelectedExercises)
        assertEquals(mapOf(4L to 120, 9L to 90), fixed.exerciseRestSeconds)
    }

    // ── Every other relationship ───────────────────────────────────────────────

    @Test
    fun `an id-0 program carries its days and workouts with it`() {
        val payload = BackupPayload(
            programs = listOf(program(0L), program(4L)),
            days = listOf(day(id = 10L, programId = 0L)),
            workouts = listOf(workout(id = 20L, programId = 0L, dayId = 10L))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals(5L, fixed.programs.first { it.name == "p0" }.id)
        assertEquals(5L, fixed.days.single().programId)
        assertEquals(5L, fixed.workouts.single().programId)
    }

    @Test
    fun `a free session attached to a program keeps its 0 dayId sentinel`() {
        val payload = BackupPayload(
            programs = listOf(program(4L)),
            days = listOf(day(id = 0L, programId = 4L), day(id = 7L, programId = 4L)),
            workouts = listOf(workout(id = 2L, programId = 4L, dayId = 0L, dayType = null))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals(4L, fixed.workouts.single().programId)
        assertEquals(0L, fixed.workouts.single().dayId)
    }

    @Test
    fun `an id-0 day carries its slots and workouts with it`() {
        val payload = BackupPayload(
            days = listOf(day(id = 0L, programId = 1L), day(id = 7L, programId = 1L)),
            slots = listOf(slot(id = 1L, exerciseId = 5L, workoutDayId = 0L)),
            workouts = listOf(workout(id = 2L, programId = 1L, dayId = 0L, dayType = "d0"))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals(8L, fixed.slots.single().workoutDayId)
        assertEquals(8L, fixed.workouts.single().dayId)
    }

    @Test
    fun `an id-0 workout carries its planned exercises with it`() {
        val payload = BackupPayload(
            workouts = listOf(workout(id = 0L, programId = 1L, dayId = 1L), workout(id = 3L, programId = 1L, dayId = 1L)),
            plannedExercises = listOf(plannedExercise(id = 1L, exerciseId = 1L, workoutId = 0L))
        )

        assertEquals(4L, payload.withZeroIdsNormalized().plannedExercises.single().workoutId)
    }

    @Test
    fun `an id-0 planned exercise carries its logged sets with it`() {
        val payload = BackupPayload(
            plannedExercises = listOf(plannedExercise(id = 0L, exerciseId = 1L), plannedExercise(id = 9L, exerciseId = 1L)),
            sets = listOf(set(id = 1L, plannedExerciseId = 0L), set(id = 2L, plannedExerciseId = 9L))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals("the set on the moved parent follows", 10L, fixed.sets.first { it.id == 1L }.plannedExerciseId)
        assertEquals("the set on an untouched parent stays", 9L, fixed.sets.first { it.id == 2L }.plannedExerciseId)
    }

    @Test
    fun `an id-0 set is renumbered even though nothing references a set`() {
        val payload = BackupPayload(sets = listOf(set(id = 0L, plannedExerciseId = 1L), set(id = 4L, plannedExerciseId = 1L)))

        val ids = payload.withZeroIdsNormalized().sets.map { it.id }.sorted()

        assertEquals(listOf(4L, 5L), ids)
    }

    // ── Leaving well alone ─────────────────────────────────────────────────────

    /** The common case: no id-0 row means the payload comes back as the same instance. */
    @Test
    fun `a payload without an id-0 row is returned untouched`() {
        val payload = BackupPayload(
            exercises = listOf(exercise(1L, "Bench Press")),
            plannedExercises = listOf(plannedExercise(id = 2L, exerciseId = 1L)),
            sets = listOf(set(id = 3L, plannedExerciseId = 2L))
        )

        assertSame(payload, payload.withZeroIdsNormalized())
    }

    /** A 0 whose parent list has no id-0 row was already dangling; leave it as found. */
    @Test
    fun `an already-dangling reference is left alone rather than invented into`() {
        val payload = BackupPayload(
            exercises = listOf(exercise(1L, "Bench Press")),
            plannedExercises = listOf(plannedExercise(id = 2L, exerciseId = 0L))
        )

        val fixed = payload.withZeroIdsNormalized()

        assertEquals("nothing to point at, so nothing changes", 0L, fixed.plannedExercises.single().exerciseId)
        assertEquals(1, fixed.exercises.size)
    }

    @Test
    fun `an empty payload is handled without inventing ids`() {
        val fixed = BackupPayload().withZeroIdsNormalized()

        assertTrue(fixed.exercises.isEmpty())
        assertTrue(fixed.sets.isEmpty())
    }

    // ── Fixtures ───────────────────────────────────────────────────────────────

    private fun exercise(id: Long, name: String, deleted: Boolean = false) =
        Exercise(id = id, name = name, isDeleted = deleted)

    private fun program(id: Long) = ProgramTemplate(id = id, name = "p$id")

    private fun day(id: Long, programId: Long) =
        WorkoutDayTemplate(id = id, programId = programId, name = "d$id", orderIndex = 1)

    private fun slot(id: Long, exerciseId: Long, workoutDayId: Long = 1L) =
        ExerciseSlot(
            id = id, workoutDayId = workoutDayId, exerciseId = exerciseId,
            orderIndex = 1, targetSets = 3, targetReps = 8
        )

    private fun workout(id: Long, programId: Long, dayId: Long, dayType: String? = null) =
        PlannedWorkout(
            id = id, scheduledDate = LocalDate.of(2026, 8, 12),
            programId = programId, dayId = dayId, dayType = dayType
        )

    private fun plannedExercise(id: Long, exerciseId: Long, workoutId: Long = 1L) =
        PlannedExercise(
            id = id, exerciseId = exerciseId, workoutId = workoutId,
            order = 1, targetSets = 3, targetReps = 8
        )

    private fun set(id: Long, plannedExerciseId: Long) =
        SetInput(
            id = id, plannedExerciseId = plannedExerciseId, setNumber = 1,
            reps = 8, weight = 100.0, volume = 800.0, estimated1RM = 125.0
        )
}
