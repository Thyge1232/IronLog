package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.domain.RotationCalculator

/**
 * Ugens andel af en rotation: lengthDays / 7.
 *
 * Retning: baselinen er ugentlig; planned tælles per rotation. En rotation på
 * 8 dage rummer 8/7 uger → target skal OP. Samme retning som
 * RotationCalculator.scaleWeeklyTarget ("14/week over 8 days = 16").
 *
 * Længde-ejerskab: RotationCalculator.rotationLength — repoets erklærede
 * "single derivation". Denne pakke afleder aldrig længde selv, og leverer
 * BEGGE rå hviledags-parametre, så rotationLengths egen prioritering
 * ("restDaysInList wins when present; never add") gælder uændret.
 *
 * AC1 (verificeret mod leveret fil): auto (-1) med trainingDays ∈ 1..7 →
 * rest = 7 − trainingDays → length = 7 → 7f/7f = 1.0f, round2 eksakt.
 * Auto med trainingDays ≥ 8 → length = trainingDays, faktor > 1 — filens egen
 * semantik ("pad to seven" korter ikke en 8-dages rotation); dokumenteret
 * domæne, ikke AC1-krænkelse.
 *
 * Faktoren beregnes ét sted (PlannedVolumeCalculator.computeLedger) og føres
 * præberegnet til både target og kæde — de kan ikke se forskellige værdier.
 */
object RotationFactor {

    fun of(
        restDaysPerRotation: Int,
        trainingDaysPerRotation: Int,
        restDaysInList: Int = 0
    ): Float = round2(
        RotationCalculator.rotationLength(
            trainingDays = trainingDaysPerRotation,
            restDaysInList = restDaysInList,
            restDaysPerRotation = restDaysPerRotation
        ) / 7f
    )

    fun of(lengthDays: Int): Float = round2(lengthDays / 7f)

    /** Delegationens auto-faktor. 1.00f eksakt (AC1): length(0, 0, -1) = 7. */
    val AUTO: Float = of(restDaysPerRotation = -1, trainingDaysPerRotation = 0)

    private fun round2(v: Float): Float = Math.round(v * 100f) / 100f
}
