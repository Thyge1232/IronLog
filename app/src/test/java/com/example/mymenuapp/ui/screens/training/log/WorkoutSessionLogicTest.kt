package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.MuscleGroup
import org.junit.Assert.assertEquals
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
