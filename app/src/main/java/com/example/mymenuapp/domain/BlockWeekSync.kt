package com.example.mymenuapp.domain

import kotlinx.serialization.json.Json

/** Rebuilds a BLOCK_DEFAULT slot for a block week. The total set count is preserved when the
 *  week adds or removes back-offs, so volume does not jump when only the RPE changes. */
object BlockWeekSync {

    data class Targets(
        val targetSets: Int,
        val targetRpe: Float,
        val strategyJson: String
    )

    fun targetsFor(
        currentSets: Int,
        currentStrategyJson: String?,
        targetReps: Int,
        config: WeekConfig,
        json: Json
    ): Targets {
        val previous = parse(currentStrategyJson, json)
        val next = ProgressionStrategy.RpeAuto(
            targetReps = targetReps,
            targetRpe = config.baseRpe,
            backoffPercentage = config.backoffPercent,
            backoffSetCount = config.backoffSets,
            smallestIncrementKg = (previous as? ProgressionStrategy.RpeAuto)?.smallestIncrementKg
                ?: DEFAULT_INCREMENT_KG
        )
        val sets = when {
            ProgressionEngine.producesBackoffs(next) ->
                ProgressionEngine.topSetCount(next, currentSets)

            ProgressionEngine.producesBackoffs(previous) ->
                ProgressionEngine.generatedSetCount(previous, currentSets)

            else -> currentSets
        }
        return Targets(
            targetSets = sets,
            targetRpe = config.baseRpe,
            strategyJson = json.encodeToString(ProgressionStrategy.serializer(), next)
        )
    }

    private fun parse(raw: String?, json: Json): ProgressionStrategy? =
        raw?.takeIf { it.isNotBlank() }?.let { value ->
            runCatching { json.decodeFromString<ProgressionStrategy>(value) }
                .getOrElse {
                    runCatching { json.decodeFromString<ProgressionStrategy.RpeAuto>(value) }
                        .getOrNull()
                }
        }

    private const val DEFAULT_INCREMENT_KG = 2.5f
}
