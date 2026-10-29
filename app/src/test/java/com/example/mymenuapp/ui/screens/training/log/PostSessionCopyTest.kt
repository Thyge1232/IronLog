package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Test

class PostSessionCopyTest {

    @Test
    fun `week skip snackbar names the block and week the lifter landed in`() {
        val payload = WeekAdvanceUndoPayload(
            programId = 1L,
            previousBlockType = BlockType.values().first(),
            previousWeekInBlock = 1,
            previousCurrentWeek = 1,
            newBlockType = BlockType.values().first(),
            newWeekInBlock = 2
        )
        assertEquals("Now ${payload.newBlockType.displayName} week 2", weekAdvancedMessage(payload))
    }

    @Test
    fun `duration delta names what it is compared against`() {
        assertEquals("vs same workout +3 min", durationDeltaText(3))
        assertEquals("vs same workout −5 min", durationDeltaText(-5))
    }
}
