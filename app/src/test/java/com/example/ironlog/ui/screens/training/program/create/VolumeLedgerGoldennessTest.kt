package com.example.ironlog.ui.screens.training.program.create

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.domain.ProgressionStrategy
import com.example.ironlog.domain.volume.CyclePlan
import com.example.ironlog.domain.volume.CycleWeek
import com.example.ironlog.domain.volume.VolumeRowStatus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The adapter maps drafts to the domain without loss; band edges are inclusive.
class VolumeLedgerGoldennessTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        serializersModule = SerializersModule {
            polymorphic(ProgressionStrategy::class) {
                subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
            }
        }
    }

    private fun week(multiplier: Float) = CycleWeek(0, BlockType.ACCUMULATION, 1, multiplier, 7.0f)

    private fun day(name: String, vararg slots: ExerciseSlotDraft) =
        WorkoutDayDraft(name = name, exercises = slots.toList().toImmutableList())

    private fun slot(sets: Int, vararg muscles: MuscleGroup, rpe: String = "9.0") =
        ExerciseSlotDraft(
            exerciseId = 1L, sets = sets.toString(), rpe = rpe,
            primaryMuscles = muscles.toList(), progressionPreset = ProgressionPreset.STRAIGHT_SETS
        )

    @Test
    fun `the adapter maps drafts to the ledger without loss`() {
        // Same scenario as PlannedVolumeCalculatorTest, but through the adapter and drafts: a mapping error in buildVolumeSummary would show as a different planned count.
        val backOffSlot = ExerciseSlotDraft(
            exerciseId = 1L, sets = "1", rpe = "9.0",
            primaryMuscles = listOf(MuscleGroup.BACK),
            progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
                ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 2, backoffPercentage = 0.85f)
            )
        )
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(4, MuscleGroup.CHEST), backOffSlot),
                day("B", slot(2, MuscleGroup.CHEST, rpe = "6.0"))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14, MuscleGroup.BACK to 10),
            hidden = emptySet(), restDaysRaw = 2, week = week(1.0f)
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.BACK }.planned)
        assertEquals(7, summary.totalPlannedSets)
        // 4-day rotation (2 training + 2 rest) -> target CHEST 8, BACK 6, both under band.
        assertEquals("7 sets · 2 off", summary.teaser)
    }

    @Test
    fun `hidden muscles are excluded from the sheet rows`() {
        val summary = buildVolumeSummary(
            days = listOf(day("A", slot(4, MuscleGroup.CHEST))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = setOf(MuscleGroup.CHEST), restDaysRaw = 2, week = week(1.0f)
        )

        assertTrue(summary.rows.none { it.muscle == MuscleGroup.CHEST })
        // The other muscles still get a row with planned 0 and no providers; zero planned sets is UNDER because band-min >= 1.
        val back = summary.rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(0, back.planned)
        assertEquals(VolumeRowStatus.UNDER, back.status)
    }

    @Test
    fun `an empty day is not a training day`() {
        // The adapter filters empty days before inputs so the domain's !isRestDay count matches without misusing restDaysInList.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(4, MuscleGroup.CHEST)),
                day("Empty")   // no exercises yet
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(), restDaysRaw = 2, week = week(1.0f)
        )

        assertEquals(1, summary.trainingDays)
        assertEquals(3, summary.rotationDays)   // 1 + 2 — not 4
        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `band edges follow the domain band - K2 adopted`() {
        // Baseline 16 x ACC week 1 (x1.10) -> target 18; the domain band (14..22) is inclusive, so p=14 is IN_BAND.
        val week = CyclePlan.cycle.first()
        val summary = buildVolumeSummary(
            days = listOf(day("A", slot(14, MuscleGroup.CHEST))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 16),
            hidden = emptySet(), restDaysRaw = -1, week = week
        )

        val row = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(18, row.chain.target)              // round(16 × 1.10)
        assertEquals(VolumeRowStatus.IN_BAND, row.status)
    }
}
