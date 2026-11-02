package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FullPromptSectionsTest {

    @Test
    fun `level three headings become their own sections`() {
        val prompt = """
            Intro line.

            ### TRAINING LOG
            - Bench Press 100 kg x 5

            ### DATA QUALITY
            - All sets completed.
        """.trimIndent()

        val sections = promptSections(prompt)

        assertEquals(3, sections.size)
        assertEquals("", sections[0].title)
        assertEquals("Intro line.", sections[0].body)
        assertEquals(3, sections[1].level)
        assertEquals("TRAINING LOG", sections[1].title)
        assertEquals("- Bench Press 100 kg x 5", sections[1].body)
        assertEquals("DATA QUALITY", sections[2].title)
    }

    @Test
    fun `level two workout dates keep their own level`() {
        val prompt = """
            ### TRAINING LOG
            ## 2026-10-24
            Bench Press 100 kg x 5
            ## 2026-10-22
            Back Squat 140 kg x 3
        """.trimIndent()

        val sections = promptSections(prompt)

        assertEquals(listOf(3, 2, 2), sections.map { it.level })
        assertEquals("2026-10-24", sections[1].title)
        assertEquals("Bench Press 100 kg x 5", sections[1].body)
    }

    @Test
    fun `blank lines inside a body are preserved`() {
        val sections = promptSections(
            """
            ### ATHLETE
            - 4 sessions/week

            - Block: Accumulation
            """.trimIndent()
        )

        assertTrue(sections.single().body.contains("\n\n"))
    }

    @Test
    fun `an empty prompt has no sections`() {
        assertTrue(promptSections("").isEmpty())
    }
}
