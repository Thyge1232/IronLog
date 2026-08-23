package com.example.mymenuapp.domain.volume

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T2 (D2): faktoren er lengthDays/7 afrundet 2 dec centralt; AC1-egenskaben —
 * auto pader til syv dage, så faktoren er præcis 1.00f.
 */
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
        // 5 træningsdage + 1 hviledag i listen, auto → length 6 → 6/7 → 0.86.
        // restDaysInList vinder over auto — rotationLengths egen prioritering, uændret.
        assertEquals(
            0.86f,
            RotationFactor.of(restDaysPerRotation = -1, trainingDaysPerRotation = 5, restDaysInList = 1)
        )
    }

    @Test
    fun `rest days in the list win over the per-rotation count - never added`() {
        // Både restDaysInList=1 og restDaysPerRotation=2 til stede: listen vinder (length 6),
        // de to lægges ALDRIG sammen (length 8 ville give 1.14). Prioriteringen er
        // rotationLength's egen — denne test pinner at pakken ikke omgår den.
        assertEquals(
            0.86f,
            RotationFactor.of(restDaysPerRotation = 2, trainingDaysPerRotation = 5, restDaysInList = 1)
        )
    }

    @Test
    fun `more than seven training days keeps the longer rotation - documented domain`() {
        // rotationLength "pad to seven" korter ikke en 8-dages rotation: length = 8 → 8/7.
        // Dokumenteret domæne, ikke AC1-krænkelse (AC1 dækker kun 1..7).
        assertEquals(1.14f, RotationFactor.of(restDaysPerRotation = -1, trainingDaysPerRotation = 8))
    }

    @Test
    fun `the delegation auto factor is exactly one`() {
        assertEquals(1.00f, RotationFactor.AUTO)
    }
}
