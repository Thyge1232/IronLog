package com.example.ironlog.domain.volume

import org.junit.Assert.assertEquals
import org.junit.Test

// The factor is lengthDays/7 rounded to 2 decimals; auto pads to seven days so it is exactly 1.00f.
class RotationFactorTest {

    @Test
    fun `auto is exactly one for one to seven training days`() {
        for (n in 1..7) {
            assertEquals(
                "trainingDays=$n",
                1.00f,
                RotationFactor.of(restDaysPerRotation = -1, trainingDaysPerRotation = n)
            )
        }
    }

    @Test
    fun `eight days over seven weeks`() {
        assertEquals(1.14f, RotationFactor.of(restDaysPerRotation = 2, trainingDaysPerRotation = 6))
    }

    @Test
    fun `a rest day inside the day list shortens the rotation`() {
        // 5 training days + 1 rest day in the list, auto -> length 6 -> 6/7 -> 0.86; the list wins over auto.
        assertEquals(
            0.86f,
            RotationFactor.of(restDaysPerRotation = -1, trainingDaysPerRotation = 5, restDaysInList = 1)
        )
    }

    @Test
    fun `rest days in the list win over the per-rotation count - never added`() {
        // With restDaysInList=1 and restDaysPerRotation=2 both present, the list wins (length 6); they are never added (length 8 would give 1.14), and the test pins that RotationFactor keeps rotationLength's priority.
        assertEquals(
            0.86f,
            RotationFactor.of(restDaysPerRotation = 2, trainingDaysPerRotation = 5, restDaysInList = 1)
        )
    }

    @Test
    fun `more than seven training days keeps the longer rotation - documented domain`() {
        // rotationLength's pad-to-seven does not shorten an 8-day rotation: length = 8 gives 8/7, a documented domain beyond 1..7.
        assertEquals(1.14f, RotationFactor.of(restDaysPerRotation = -1, trainingDaysPerRotation = 8))
    }

    @Test
    fun `the delegation auto factor is exactly one`() {
        assertEquals(1.00f, RotationFactor.AUTO)
    }
}
