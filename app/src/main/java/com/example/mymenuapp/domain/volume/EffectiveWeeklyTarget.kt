package com.example.mymenuapp.domain.volume

/**
 * Den ENDELIGE target-funktion: baseline × blok × rotation, clamp og
 * heltalsrunding ét sted. Alle flader læser her (cockpit nu; log-bjælke,
 * AiExport, MuscleTargetEditorSheet via Fase 1-migration — gate 7).
 *
 * rotationFactor modtages PRÆBEREGNET og afrundet (RotationFactor.of). Denne
 * funktion kender ikke hviledags-semantik — ren aritmetik. Ét beregningssted
 * i computeLedger fodrer både target og kæde.
 *
 * Ejer clamp-grænserne — de eneste i volumen-pakken.
 */
object EffectiveWeeklyTarget {
    const val CLAMP_MIN = 2
    const val CLAMP_MAX = 36

    enum class ClampVerdict { NONE, HIGH, LOW }

    data class TargetResult(val target: Int, val clampVerdict: ClampVerdict)

    fun effective(
        rawBaseline: Int?,
        defaultBaseline: Int,
        volumeMultiplier: Float,
        rotationFactor: Float
    ): TargetResult {
        val base = (rawBaseline ?: defaultBaseline).toFloat()
        // AC1: ved auto er rotationFactor præcis 1.00f og x * 1.00f == x eksakt
        // i IEEE 754 — delegationen er byte-identisk med legacy-formlen under auto.
        val rounded = Math.round(base * volumeMultiplier * rotationFactor).toInt()
        return when {
            rounded > CLAMP_MAX -> TargetResult(CLAMP_MAX, ClampVerdict.HIGH)
            rounded < CLAMP_MIN -> TargetResult(CLAMP_MIN, ClampVerdict.LOW)
            else -> TargetResult(rounded, ClampVerdict.NONE)
        }
    }
}
