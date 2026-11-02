package com.example.mymenuapp.domain

import kotlinx.serialization.json.Json

/** Rebuilds a BLOCK_DEFAULT slot for a block week. When the week drops the back-offs, their
 *  sets are carried into the declared count so volume does not jump with only the RPE. */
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
            smallestIncrementKg = ProgressionStrategyParser.smallestIncrementKg(previous)
                ?: DEFAULT_INCREMENT_KG
        )
        val sets = when {
            ProgressionEngine.producesBackoffs(next) ->
                ProgressionEngine.topSetCount(next, currentSets)

            ProgressionEngine.producesBackoffs(previous) ->
                ProgressionEngine.generatedSetCount(previous, currentSets)

            currentSets == 1 ->
                1 + BlockType.ACCUMULATION.weekConfig(1).backoffSets

            else -> currentSets
        }
        return Targets(
            targetSets = sets,
            targetRpe = config.baseRpe,
            strategyJson = json.encodeToString(ProgressionStrategy.serializer(), next)
        )
    }

    private fun parse(raw: String?, json: Json): ProgressionStrategy? =
        ProgressionStrategyParser.parseOrNull(raw, json)

    private const val DEFAULT_INCREMENT_KG = 2.5f
}
