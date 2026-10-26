package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TrainingProgramListMetaTest {

    @Test
    fun `program meta binds separators to the preceding word`() {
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
            "7-day rotation\u00A0· 4 training days\u00A0· Intensification week 2/3",
            meta
        )
        assertFalse(meta.contains(" · "))
    }
}
