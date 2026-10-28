package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** The preset decides which numbers the lifter is judged against; these pin that one answer. */
class ProgressionPresetResolutionTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun strategyJson(
        targetRpe: Float,
        backoffPercentage: Float = 0.85f,
        backoffSetCount: Int = 2,
    ): String = json.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetRpe = targetRpe,
            targetReps = 8,
            backoffPercentage = backoffPercentage,
            backoffSetCount = backoffSetCount,
        )
    )

    @Test
    fun `a slot with no strategy is manual, not HIT`() {
        // A missing strategy JSON was inferred as HIT_STANDARD, so every legacy slot without a
        // strategy showed a preset the lifter never chose (R4:LOGIC-013c).
        assertEquals(
            ProgressionPreset.NONE,
            jsonToPreset(json, null, BlockType.ACCUMULATION, weekInBlock = 1)
        )
        assertEquals(
            ProgressionPreset.NONE,
            jsonToPreset(json, "", BlockType.ACCUMULATION, weekInBlock = 1)
        )
    }

    @Test
    fun `a double progression strategy resolves to its own preset`() {
        val doubleJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12),
        )

        val inferred = jsonToPreset(
            jsonParser = json,
            json = doubleJson,
            blockType = BlockType.ACCUMULATION,
            weekInBlock = 1,
        )

        assertEquals(ProgressionPreset.DOUBLE_PROGRESSION, inferred)
    }

    @Test
    fun `stored column wins over what the strategy JSON looks like`() {
        // Accumulation wk1 JSON (RPE 7.0) still sitting on a slot while the program has moved to
        // Intensification wk2 (RPE 8.5). Inference calls this CUSTOM because the numbers no longer
        // match the week; the column says what the slot actually is.
        val resolved = resolveProgressionPreset(
            jsonParser = json,
            storedPreset = ProgressionPreset.BLOCK_DEFAULT.name,
            strategyJson = strategyJson(targetRpe = 7.0f),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 2,
        )

        assertEquals(
            "a stale strategy JSON must not be able to reclassify a stored BLOCK_DEFAULT slot",
            ProgressionPreset.BLOCK_DEFAULT,
            resolved
        )
    }

    @Test
    fun `inference would have disagreed in exactly that case`() {
        // Guards the premise of the test above: if this ever stops returning CUSTOM, the two
        // resolutions no longer differ and the test above stops proving anything.
        val inferred = jsonToPreset(
            jsonParser = json,
            json = strategyJson(targetRpe = 7.0f),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 2,
        )

        assertEquals(ProgressionPreset.CUSTOM, inferred)
    }

    @Test
    fun `straight sets stays straight sets even when the block also programs zero backoffs`() {
        // Intensification wk3, Peak and Deload all set backoffSets to 0, so a straight-set slot
        // matching the week's RPE is indistinguishable from a block-default one by inference.
        val stored = resolveProgressionPreset(
            jsonParser = json,
            storedPreset = ProgressionPreset.STRAIGHT_SETS.name,
            strategyJson = strategyJson(targetRpe = 9.0f, backoffPercentage = 0f, backoffSetCount = 0),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 3,
        )

        assertEquals(ProgressionPreset.STRAIGHT_SETS, stored)
    }

    @Test
    fun `falls back to inference when the column is empty`() {
        // The column is nullable and rows written before it existed have nothing else.
        val resolved = resolveProgressionPreset(
            jsonParser = json,
            storedPreset = null,
            strategyJson = strategyJson(targetRpe = 8.5f, backoffSetCount = 1),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 2,
        )

        assertEquals(ProgressionPreset.BLOCK_DEFAULT, resolved)
    }

    @Test
    fun `a blank column is treated as absent, not as a parse failure`() {
        val resolved = resolveProgressionPreset(
            jsonParser = json,
            storedPreset = "   ",
            strategyJson = strategyJson(targetRpe = 8.5f, backoffSetCount = 1),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 2,
        )

        assertEquals(ProgressionPreset.BLOCK_DEFAULT, resolved)
    }

    @Test
    fun `an unrecognised column value falls back rather than throwing`() {
        // A value written by an older build, or a renamed enum constant.
        val resolved = resolveProgressionPreset(
            jsonParser = json,
            storedPreset = "SOMETHING_THAT_NO_LONGER_EXISTS",
            strategyJson = strategyJson(targetRpe = 8.5f, backoffSetCount = 1),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 2,
        )

        assertEquals(ProgressionPreset.BLOCK_DEFAULT, resolved)
    }
}
