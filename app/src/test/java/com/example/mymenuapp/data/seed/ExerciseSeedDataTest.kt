package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.models.Exercise
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseSeedDataTest {

    private fun keyOf(exercise: Exercise): List<String> =
        listOf(
            exercise.name,
            exercise.equipment?.name.orEmpty(),
            exercise.brand.orEmpty(),
            exercise.primaryMuscles.joinToString(),
            exercise.secondaryMuscles.joinToString(),
            exercise.preferredIncrementKg.toString()
        )

    @Test
    fun `no two seed exercises are exact duplicates`() {
        val keys = ExerciseSeedData.allTemplates.map { keyOf(it) }

        assertEquals("Seed contains an exact duplicate", keys.size, keys.distinct().size)
    }

    @Test
    fun `only one technogym chest press remains`() {
        val count = ExerciseSeedData.allTemplates.count {
            it.name == "Chest Press" && it.brand == "TECHNOGYM"
        }

        assertEquals(1, count)
    }

    @Test
    fun `only one matrix seated leg curl remains`() {
        val count = ExerciseSeedData.allTemplates.count {
            it.name == "Seated Leg Curl" && it.brand == "MATRIX"
        }

        assertEquals(1, count)
    }
}
