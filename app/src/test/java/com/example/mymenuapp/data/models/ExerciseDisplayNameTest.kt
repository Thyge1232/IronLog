package com.example.mymenuapp.data.models

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Two machines that share a movement name are separate exercises with separate history, and their
 * loads are not comparable. The AI export and the CSV both wrote the bare name, so a Matrix leg
 * press and a Gym80 leg press appeared as one exercise whose weight jumped without explanation.
 */
class ExerciseDisplayNameTest {

    private fun exercise(name: String, brand: String? = null) =
        Exercise(id = 1L, name = name, brand = brand)

    @Test
    fun `a branded machine carries its brand`() {
        assertEquals("Leg Press · Matrix", exercise("Leg Press", "Matrix").displayName())
    }

    @Test
    fun `two brands of the same movement do not collide`() {
        val matrix = exercise("Leg Press", "Matrix").displayName()
        val gym80 = exercise("Leg Press", "Gym80").displayName()

        assertNotEquals(matrix, gym80)
    }

    @Test
    fun `an exercise without a brand is unchanged`() {
        assertEquals("Deadlift", exercise("Deadlift").displayName())
    }

    @Test
    fun `a blank brand does not leave a dangling separator`() {
        // Blank is what an emptied text field stores, and " Bench Press · " reads as a bug.
        assertEquals("Bench Press", exercise("Bench Press", "").displayName())
        assertEquals("Bench Press", exercise("Bench Press", "   ").displayName())
    }
}

private fun assertNotEquals(a: Any?, b: Any?) =
    org.junit.Assert.assertNotEquals(a, b)
