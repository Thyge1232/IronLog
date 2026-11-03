package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.repository.SessionStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CopyHistoryDurationTest {

    private val today = LocalDate.of(2026, 10, 24)

    @Test
    fun `several exercises fall back to the count`() {
        assertEquals(
            "3 exercises",
            sessionMetaLabel(SessionStats(exerciseCount = 3, totalVolumeKg = 12_340.0))
        )
    }

    @Test
    fun `one exercise is singular`() {
        assertEquals(
            "1 exercise",
            sessionMetaLabel(SessionStats(exerciseCount = 1, totalVolumeKg = 850.0))
        )
    }

    @Test
    fun `three names say which session it was`() {
        assertEquals(
            "Bench Press, Incline Press, Cable Row",
            sessionMetaLabel(
                SessionStats(
                    exerciseCount = 3,
                    totalVolumeKg = 12_340.0,
                    exerciseNames = listOf("Bench Press", "Incline Press", "Cable Row")
                )
            )
        )
    }

    @Test
    fun `exercises beyond the three named ones are counted`() {
        assertEquals(
            "Bench Press, Incline Press, Cable Row +2",
            sessionMetaLabel(
                SessionStats(
                    exerciseCount = 5,
                    totalVolumeKg = 0.0,
                    exerciseNames = listOf(
                        "Bench Press", "Incline Press", "Cable Row", "Deadlift", "Squat"
                    )
                )
            )
        )
    }

    @Test
    fun `duration and volume are no longer part of the row`() {
        val label = sessionMetaLabel(
            SessionStats(exerciseCount = 3, totalVolumeKg = 12_340.6)
        )
        assertEquals("3 exercises", label)
        assertFalse(label!!.contains("min"))
        assertFalse(label.contains("kg"))
    }

    @Test
    fun `unknown exercises are omitted instead of shown as zero`() {
        assertNull(sessionMetaLabel(null))
        assertNull(sessionMetaLabel(SessionStats(exerciseCount = 0, totalVolumeKg = 0.0)))
        assertNull(sessionMetaLabel(SessionStats(exerciseCount = 0, totalVolumeKg = 12_340.6)))
    }

    @Test
    fun `sheet title names the target date`() {
        assertEquals("Copy to Sat, Oct 24", copySheetTitle(today))
    }

    @Test
    fun `sheet title has no date without a target`() {
        assertEquals("Copy workout", copySheetTitle(null))
    }

    @Test
    fun `row date drops the year inside this year`() {
        assertEquals("Fri, Oct 16", sessionDateLabel(LocalDate.of(2026, 10, 16), today))
    }

    @Test
    fun `row date keeps the year for older sessions`() {
        assertEquals("Thu, Oct 16, 2025", sessionDateLabel(LocalDate.of(2025, 10, 16), today))
    }
}
