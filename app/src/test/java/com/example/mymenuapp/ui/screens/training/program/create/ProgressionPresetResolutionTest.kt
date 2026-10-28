package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionPreset
import org.junit.Assert.assertEquals
import org.junit.Test

/** The preset decides which numbers the lifter is judged against; these pin that one answer. */
class ProgressionPresetResolutionTest {

    @Test
    fun `a null column is the declared default, not CUSTOM`() {
        // Rows written before the column existed must follow the week like any other
        // BLOCK_DEFAULT slot; inferring from a stale JSON made them CUSTOM and froze the RPE.
        assertEquals(ProgressionPreset.BLOCK_DEFAULT, ProgressionPreset.fromStored(null))
    }

    @Test
    fun `a blank column is treated as absent`() {
        assertEquals(ProgressionPreset.BLOCK_DEFAULT, ProgressionPreset.fromStored("   "))
    }

    @Test
    fun `an unrecognised value falls back rather than throwing`() {
        // A value written by an older build, or a renamed enum constant.
        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            ProgressionPreset.fromStored("SOMETHING_THAT_NO_LONGER_EXISTS"),
        )
    }

    @Test
    fun `an explicit manual preset stays manual`() {
        // NULL now means BLOCK_DEFAULT, so the one preset that must not follow the week
        // has to survive on its own name.
        assertEquals(
            ProgressionPreset.NONE,
            ProgressionPreset.fromStored(ProgressionPreset.NONE.name),
        )
    }
}
