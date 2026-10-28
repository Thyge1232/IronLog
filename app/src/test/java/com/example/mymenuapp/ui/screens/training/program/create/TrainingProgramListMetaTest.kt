package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TrainingProgramListMetaTest {

    @Test
    fun `program meta separates rotation and days without a dangling separator`() {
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

        assertEquals("7-day rotation, 4 training days", meta)
        assertFalse(meta.contains("·"))
        assertEquals("Intensification week 2/3", programWeekLabel(summary))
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

        assertEquals("7-day rotation, 1 training day", programMeta(summary))
    }
}
