package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T5 — efter migrationen (2026-08-23): arket ER domænet, så gyldenheds-oraklet er væk.
 * Det der er tilbage og værd at pinne:
 *  - adapteren mapper draft'erne til domænet uden tab (K-adapter);
 *  - K2-adoptionen: båndkanter er inklusive (legacy's eksakte 20 %-tærskel er historie);
 *  - arket viser alle ikke-skjulte muskler, også dem uden leverandører.
 */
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
        // Samme historie som PlannedVolumeCalculatorTest, men gennem ADAPTEREN og draft'erne:
        // en mapping-fejl i buildPlannedVolumeSummary (forkert dayId, tabt slot, fejl-parset
        // sets) ville vise sig her som et andet planned-tal.
        val backOffSlot = ExerciseSlotDraft(
            exerciseId = 1L, sets = "1", rpe = "9.0",
            primaryMuscles = listOf(MuscleGroup.BACK),
            progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
                ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 2, backoffPercentage = 0.85f)
            )
        )
        val summary = buildPlannedVolumeSummary(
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
        // 4-dages rotation (2 træning + 2 hvile) → target CHEST 8, BACK 6 — begge under båndet.
        assertEquals("7 sets · 2 off", summary.teaser)
    }

    @Test
    fun `hidden muscles are excluded from the sheet rows`() {
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", slot(4, MuscleGroup.CHEST))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = setOf(MuscleGroup.CHEST), restDaysRaw = 2, week = week(1.0f)
        )

        assertTrue(summary.rows.none { it.muscle == MuscleGroup.CHEST })
        // De øvrige muskler får stadig en række — planned 0, ingen leverandører (D5).
        // Adversarial-fund 3: p==0 er UNDER (band-min ≥ 1), hvor legacy sagde NOT_TRAINED.
        val back = summary.rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(0, back.planned)
        assertEquals(VolumeRowStatus.UNDER, back.status)
    }

    @Test
    fun `an empty day is not a training day`() {
        // Legacy talte days.count { exercises.isNotEmpty() }; adapteren filtrerer tomme dage
        // FØR inputs, så domænets !isRestDay-tælling giver samme tal (adversarial-fund 2) —
        // uden at misbruge restDaysInList (som ville vinde over restDaysPerRotation).
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", slot(4, MuscleGroup.CHEST)),
                day("Empty")   // ingen øvelser endnu
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(), restDaysRaw = 2, week = week(1.0f)
        )

        assertEquals(1, summary.trainingDays)
        assertEquals(3, summary.rotationDays)   // 1 + 2 — ikke 4
        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `band edges follow the domain band - K2 adopted`() {
        // Baseline 16 × ACC uge 1 (×1.10) → target 18. Legacy's eksakte tærskel dømte p=14
        // UNDER (−22 %); domæne-båndet (14..22) er floor/ceil-inklusivt → IN_BAND.
        // Migrationen ER adoptionen: arket aflæser nu domænet (K2-pinnet, ejer-bekræftet).
        val week = CyclePlan.cycle.first()
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", slot(14, MuscleGroup.CHEST))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 16),
            hidden = emptySet(), restDaysRaw = -1, week = week
        )

        val row = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(18, row.chain.target)              // round(16 × 1.10)
        assertEquals(VolumeRowStatus.IN_BAND, row.status)
    }
}
