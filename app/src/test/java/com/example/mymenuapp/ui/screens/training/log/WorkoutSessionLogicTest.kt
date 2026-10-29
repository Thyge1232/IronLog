package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.LoggedSetData
import com.example.mymenuapp.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Which muscles the day actually works; the seeded baselines are targets, not volume (R4:UX-003). */
class WorkoutSessionLogicTest {

    private val date = LocalDate.of(2026, 3, 4)

    private fun page(vararg exercises: ExerciseWithSets) =
        testPage(date, exercises = exercises.toList())

    @Test
    fun `a muscle with a planned set counts as the day's work`() {
        val muscles = musclesWithDayVolume(page(testExercise()))

        assertEquals(setOf(MuscleGroup.CHEST), muscles)
    }

    @Test
    fun `an exercise with no sets contributes no muscle`() {
        // A seeded target of 12 for all eleven muscles is not work; an empty card is not either.
        val muscles = musclesWithDayVolume(page(testExercise(sets = emptyList())))

        assertEquals(emptySet<MuscleGroup>(), muscles)
    }

    private val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12)

    private fun logged(reps: Int, rpe: Float?, n: Int = 1) =
        LoggedSetData(setNumber = n, weight = 50.0, reps = reps, rpe = rpe)

    @Test
    fun `a double-progression card says RPE is missing when top-of-range sets have none`() {
        assertTrue(isDoubleProgressionRpeMissing(dp, listOf(logged(12, null), logged(12, 8f, 2))))
    }

    @Test
    fun `no RPE note when the reps already explain the hold, or the RPE is there`() {
        assertFalse(isDoubleProgressionRpeMissing(dp, listOf(logged(10, null))))
        assertFalse(isDoubleProgressionRpeMissing(dp, listOf(logged(12, 8f))))
        assertFalse(isDoubleProgressionRpeMissing(dp, emptyList()))
    }

    @Test
    fun `a fully logged bodyweight day still counts its muscle`() {
        // Volume is 0 with no load; the sets were still performed, so the muscle must stay on the bar.
        val muscles = musclesWithDayVolume(
            page(
                testExercise(
                    sets = listOf(
                        testSet(id = 1000L, weight = 0.0, reps = 8, isCompleted = true)
                    )
                )
            )
        )

        assertEquals(setOf(MuscleGroup.CHEST), muscles)
    }
}
