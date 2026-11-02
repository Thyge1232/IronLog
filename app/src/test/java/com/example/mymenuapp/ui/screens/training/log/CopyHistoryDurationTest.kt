package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.SessionStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CopyHistoryDurationTest {

    private fun session(durationMinutes: Long?) = PlannedWorkout(
        id = 1L,
        scheduledDate = LocalDate.of(2026, 10, 16),
        programId = 1L,
        dayId = 1L,
        dayType = "Push A",
        durationMinutes = durationMinutes
    )

    @Test
    fun `several exercises, minutes and grouped volume`() {
        assertEquals(
            "3 exercises · 47 min · 12,340 kg",
            sessionMetaLabel(session(47), SessionStats(exerciseCount = 3, totalVolumeKg = 12_340.0))
        )
    }

    @Test
    fun `one exercise and duration over an hour`() {
        assertEquals(
            "1 exercise · 1 h 05 min · 850 kg",
            sessionMetaLabel(session(65), SessionStats(exerciseCount = 1, totalVolumeKg = 850.0))
        )
    }

    @Test
    fun `three names say which session it was`() {
        assertEquals(
            "Bench Press, Incline Press, Cable Row · 47 min · 12,340 kg",
            sessionMetaLabel(
                session(47),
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
            "Bench Press, Incline Press, Cable Row +2 · 40 min",
            sessionMetaLabel(
                session(40),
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
    fun `volume rounds to whole kg`() {
        assertEquals(
            "12,341 kg",
            sessionMetaLabel(session(null), SessionStats(exerciseCount = 0, totalVolumeKg = 12_340.6))
        )
    }

    @Test
    fun `unknown fields are omitted instead of shown as zero`() {
        assertNull(sessionMetaLabel(session(null), null))
        assertNull(sessionMetaLabel(session(0), SessionStats(exerciseCount = 0, totalVolumeKg = 0.0)))
        // Volumen under 0,5 kg runder til 0 og må ikke blive "0 kg".
        assertNull(sessionMetaLabel(session(null), SessionStats(exerciseCount = 0, totalVolumeKg = 0.4)))
    }

    @Test
    fun `missing stats keeps duration`() {
        assertEquals("47 min", sessionMetaLabel(session(47), null))
    }
}
