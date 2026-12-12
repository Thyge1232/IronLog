package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        assertEquals("Intensification · Week 2 of 3", programWeekLabel(summary))
    }

    @Test
    fun `rest days in the list win over the rotation setting`() {
        // Cockpittet regner med restDaysInList; listen skal vise samme længde (R9:LOGIC-016).
        val summary = ProgramSummary(
            program = ProgramTemplate(
                name = "Upper/Lower",
                blockType = BlockType.INTENSIFICATION.name,
                weekInBlock = 2,
                restDaysPerRotation = 3
            ),
            dayNames = null,
            daysCount = 4,
            restDaysInList = 1,
            exerciseCount = 0,
            lastTrainedDate = null
        )

        assertEquals("5-day rotation, 4 training days", programMeta(summary))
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

    @Test
    fun `recency is measured from the screen's date, not the device clock`() {
        val today = LocalDate.of(2030, 1, 15)

        assertEquals("Trained today", formatRecency(LocalDate.of(2030, 1, 15), today))
        assertEquals("Last trained 3d ago", formatRecency(LocalDate.of(2030, 1, 12), today))
        assertNull(formatRecency(null, today))
    }

    @Test
    fun `active program week label formats block and Week X of Y`() {
        val summary = ProgramSummary(
            program = ProgramTemplate(
                name = "Upper/Lower",
                blockType = BlockType.INTENSIFICATION.name,
                weekInBlock = 2
            ),
            dayNames = "Upper A, Lower A",
            daysCount = 2,
            exerciseCount = 8,
            lastTrainedDate = null
        )

        assertEquals("Intensification · Week 2 of 3", activeProgramWeekLabel(summary))
        assertEquals("Upper A · Lower A", programSplitPreview(summary.dayNames))
        assertNull(programSplitPreview(null))
        assertNull(programSplitPreview(" , "))
    }
}
