package com.example.ironlog.ui.screens.training.program.create

import com.example.ironlog.domain.HardSetConstants
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Rules in the Custom sheet and progression picker: straight sets raise weight, manual does not, back-offs edit in Custom, and HIT names do not promise a single set to failure.
class CustomProgressionRulesTest {

    private val belowFloor = ProgressionStrategy.RpeAuto(
        targetRpe = 6.5f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    @Test
    fun `a top set under the volume floor is lifted to it when back-offs exist`() {
        assertEquals(7.0f, sanitizeCustomStrategy(belowFloor).targetRpe, 0f)
        // Without back-offs there is no floor to hit.
        assertEquals(6.5f, sanitizeCustomStrategy(belowFloor.copy(backoffSetCount = 0)).targetRpe, 0f)
    }

    @Test
    fun `only rpes that keep the top set above the floor are offered with back-offs`() {
        // The Custom sheet always has at least one back-off, so 6.5 is never offered.
        assertFalse(customRpePresets().any { it < HardSetConstants.RPE_THRESHOLD })
        assertEquals(5, customRpePresets().size)
        assertEquals(HardSetConstants.RPE_THRESHOLD, customRpePresets().first(), 0f)
    }

    @Test
    fun `the help text names the back-off rpe actually used`() {
        assertEquals(
            "Back-offs are at @7 — 2 RPE under the top set — so they count as volume.",
            backoffHelpText(9.0f)
        )
        assertEquals(
            "Back-offs are at @7 — 1 RPE under the top set — so they count as volume.",
            backoffHelpText(8.0f)
        )
        assertEquals(
            "Back-offs are at @7 — the same RPE as the top set — so they count as volume.",
            backoffHelpText(7.0f)
        )
    }

    @Test
    fun `the volume line counts every generated set`() {
        assertEquals("1 top set + 2 back-offs = 3 hard sets in volume.", volumeSetsText(2))
        assertEquals("1 top set + 1 back-off = 2 hard sets in volume.", volumeSetsText(1))
    }

    // Straight sets raise the weight and Manual does not; the rows must still look different.
    @Test
    fun `straight sets names the weight increase while manual names that weight never moves`() {
        assertEquals(
            "Same weight on every set · +2.5 kg when every set hits reps and RPE",
            ProgressionPreset.STRAIGHT_SETS.pickerRowDescription(2.5f)
        )
        assertEquals(
            "Same weight on every set · +5 kg when every set hits reps and RPE",
            ProgressionPreset.STRAIGHT_SETS.pickerRowDescription(5f)
        )
        assertEquals(
            "Fixed weight and reps · no weight progression",
            ProgressionPreset.NONE.pickerRowDescription()
        )
    }

    // Back-off count is edited in Custom, which keeps the weight progression.
    @Test
    fun `the sets hint points at Custom and not at Manual`() {
        val hint = setsFollowText(ProgressionPreset.BLOCK_DEFAULT, null, 2)

        assertTrue(hint.endsWith("Change Progression to Custom to set them yourself."))
    }

    // The HIT name does not promise a single set to failure.
    @Test
    fun `the hit preset is named after its top set`() {
        assertEquals("Heavy top set", ProgressionPreset.HIT_STANDARD.tagLabel())
    }
}
