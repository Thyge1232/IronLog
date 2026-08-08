package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.RotationCalculator
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The program builder's planned-volume figures are the design-time half of a pair: the analytics
 * heatmap and the logging bar show what has actually been done over the same rotation. Both
 * halves have to be denominated the same way, or the two numbers cannot be read against each
 * other — which is exactly what went wrong before, in opposite directions.
 */
class PlannedVolumeSummaryTest {

    private fun day(name: String, vararg slots: ExerciseSlotDraft) =
        WorkoutDayDraft(name = name, exercises = slots.toList().toImmutableList())

    private fun slot(sets: Int, vararg muscles: MuscleGroup) =
        ExerciseSlotDraft(
            exerciseId = 1L,
            sets = sets.toString(),
            primaryMuscles = muscles.toList()
        )

    @Test
    fun `the target is scaled onto the rotation, not the plan down to a week`() {
        // 5 training days + 3 rest = an 8-day rotation. A weekly chest target of 14 becomes 16
        // over eight days, and the 16 planned sets are reported raw — same units as the running
        // count on the analytics heatmap, which is the point.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(sets = 8, MuscleGroup.CHEST)),
                day("B", slot(sets = 8, MuscleGroup.CHEST)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            effectiveTargets = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 3
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals("planned sets stay in rotation units", 16, chest.planned)
        assertEquals("14 a week over 8 days", 16, chest.target)
        assertEquals(VolumeRowStatus.ON_TARGET, chest.status)
    }

    @Test
    fun `the same plan on a seven-day rotation compares against the untouched weekly target`() {
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(sets = 7, MuscleGroup.CHEST)),
                day("B", slot(sets = 7, MuscleGroup.CHEST)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            effectiveTargets = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 2 // 5 + 2 = 7
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(14, chest.planned)
        assertEquals("a seven-day rotation leaves the weekly target as-is", 14, chest.target)
        assertEquals(VolumeRowStatus.ON_TARGET, chest.status)
    }

    @Test
    fun `a longer rotation does not turn the same weekly rate into overtraining`() {
        // The trap the old normalisation hid: 16 planned sets against a raw weekly target of 14
        // reads as +14% over — but across 8 days it IS 14 a week. The scaled target says so.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(sets = 16, MuscleGroup.BACK)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            effectiveTargets = mapOf(MuscleGroup.BACK to 14),
            hidden = emptySet(),
            restDaysRaw = 3
        )

        val back = summary.rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(0, back.deltaPercent)
        assertEquals(VolumeRowStatus.ON_TARGET, back.status)
    }

    @Test
    fun `genuine overshoot is still reported`() {
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(sets = 30, MuscleGroup.BICEPS)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            effectiveTargets = mapOf(MuscleGroup.BICEPS to 14),
            hidden = emptySet(),
            restDaysRaw = 3
        )

        val biceps = summary.rows.first { it.muscle == MuscleGroup.BICEPS }
        assertEquals(VolumeRowStatus.OVER, biceps.status)
    }

    @Test
    fun `rotation length comes from the shared derivation`() {
        // Auto (-1) must pad to a seven-day week here exactly as it does for the heatmap.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(sets = 4, MuscleGroup.QUADS)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0))
            ),
            effectiveTargets = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = -1
        )

        assertEquals(3, summary.trainingDays)
        assertEquals(RotationCalculator.DEFAULT_LENGTH_DAYS, summary.rotationDays)
    }
}
