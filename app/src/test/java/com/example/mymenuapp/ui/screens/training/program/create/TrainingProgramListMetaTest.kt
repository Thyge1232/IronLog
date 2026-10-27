package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TrainingProgramListMetaTest {

    @Test
    fun `program meta binds separators to the following word`() {
        val summary = ProgramSummary(
            program = ProgramTemplate(
                name = "Upper/Lower",
                blockType = BlockType.INTENSIFICATION.name,
                weekInBlock = 2
            ),
            dayNames = null,
            daysCount = 4,
            exerciseCount = 0,
            lastTrainedDate = null
        )

        val meta = programMeta(summary)

        assertEquals(
            "7-day rotation ·\u00A04 training days ·\u00A0Intensification week 2/3",
            meta
        )
        assertFalse(meta.contains("· "))
    }

    @Test
    fun `program meta says one training day in singular`() {
        val summary = ProgramSummary(
            program = ProgramTemplate(
                name = "Full Body",
                blockType = BlockType.INTENSIFICATION.name,
                weekInBlock = 2
            ),
            dayNames = null,
            daysCount = 1,
            exerciseCount = 0,
            lastTrainedDate = null
        )

        assertEquals(
            "7-day rotation ·\u00A01 training day ·\u00A0Intensification week 2/3",
            programMeta(summary)
        )
    }
}
