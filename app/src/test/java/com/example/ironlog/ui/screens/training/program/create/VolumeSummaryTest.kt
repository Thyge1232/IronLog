package com.example.ironlog.ui.screens.training.program.create

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.HardSetConstants
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.domain.ProgressionStrategy
import com.example.ironlog.domain.RotationCalculator
import com.example.ironlog.domain.volume.CycleWeek
import com.example.ironlog.domain.volume.VolumeRowStatus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// The sheet is an adapter over the domain (PlannedVolumeCalculator); `week` is synthetic.
class VolumeSummaryTest {

    // Mirrors DatabaseModule's @Named("ironlog_json") provider: the polymorphic module lets a stored strategy decode back to RpeAuto.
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

    // Synthetic week: the multiplier is the test premise, not BlockType's calendar.
    private fun week(multiplier: Float) = CycleWeek(0, BlockType.ACCUMULATION, 1, multiplier, 7.0f)

    private fun day(name: String, vararg slots: ExerciseSlotDraft) =
        WorkoutDayDraft(name = name, exercises = slots.toList().toImmutableList())

    // Preset must be explicit: ExerciseSlotDraft's default (HIT_STANDARD) creates back-offs.
    private fun slot(sets: Int, vararg muscles: MuscleGroup, rpe: String = "9.0") =
        ExerciseSlotDraft(
            exerciseId = 1L,
            sets = sets.toString(),
            rpe = rpe,
            primaryMuscles = muscles.toList(),
            progressionPreset = ProgressionPreset.STRAIGHT_SETS
        )

    // A slot whose progression generates back-offs, exactly as the logging side will read it.
    private fun backoffSlot(
        sets: Int,
        vararg muscles: MuscleGroup,
        targetRpe: Float = 9.0f,
        backoffSetCount: Int = 2,
        backoffPercentage: Float = 0.85f
    ) = ExerciseSlotDraft(
        exerciseId = 1L,
        sets = sets.toString(),
        rpe = targetRpe.toString(),
        primaryMuscles = muscles.toList(),
        progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(
                targetRpe = targetRpe,
                backoffSetCount = backoffSetCount,
                backoffPercentage = backoffPercentage
            )
        )
    )

    @Test
    fun `the target is scaled onto the rotation, not the plan down to a week`() {
        // 5 training days + 3 rest = an 8-day rotation; a weekly chest target of 14 becomes 16 over eight days, and the 16 planned sets are reported raw, in the same units as the analytics heatmap count.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 8, MuscleGroup.CHEST)),
                day("B", slot(sets = 8, MuscleGroup.CHEST)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 3,
            week = week(1.0f)
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals("planned sets stay in rotation units", 16, chest.planned)
        assertEquals("14 a week over 8 days", 16, chest.chain.target)
        assertEquals(VolumeRowStatus.IN_BAND, chest.status)
    }

    @Test
    fun `the same plan on a seven-day rotation compares against the untouched weekly target`() {
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 7, MuscleGroup.CHEST)),
                day("B", slot(sets = 7, MuscleGroup.CHEST)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 2, // 5 + 2 = 7
            week = week(1.0f)
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(14, chest.planned)
        assertEquals("a seven-day rotation leaves the weekly target as-is", 14, chest.chain.target)
        assertEquals(VolumeRowStatus.IN_BAND, chest.status)
    }

    @Test
    fun `a longer rotation does not turn the same weekly rate into overtraining`() {
        // 16 planned sets against a raw weekly target of 14 reads as +14% over, but across 8 days it is 14 a week.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 16, MuscleGroup.BACK)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.BACK to 14),
            hidden = emptySet(),
            restDaysRaw = 3,
            week = week(1.0f)
        )

        val back = summary.rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(0, back.deltaPercent)
        assertEquals(VolumeRowStatus.IN_BAND, back.status)
    }

    @Test
    fun `genuine overshoot is still reported`() {
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 30, MuscleGroup.BICEPS)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.BICEPS to 14),
            hidden = emptySet(),
            restDaysRaw = 3,
            week = week(1.0f)
        )

        val biceps = summary.rows.first { it.muscle == MuscleGroup.BICEPS }
        assertEquals(VolumeRowStatus.OVER, biceps.status)
    }


    @Test
    fun `a set planned below the hard-set threshold is not counted`() {
        // The logged side only counts RPE 7 and up, so planned light work must also be filtered or it would show as a shortfall.
        val summary = buildVolumeSummary(
            days = listOf(
                day(
                    "A",
                    slot(sets = 6, MuscleGroup.CHEST, rpe = "9.0"),
                    slot(sets = 6, MuscleGroup.CHEST, rpe = "6.0")
                )
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 6, // 1 + 6 = a 7-day rotation
            week = week(1.0f)
        )

        assertEquals(6, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a back-off planned at exactly the threshold still counts`() {
        // ProgressionEngine floors back-offs at HardSetConstants.RPE_THRESHOLD and isHardSet compares with >=, so the boundary case is the normal case.
        val summary = buildVolumeSummary(
            days = listOf(
                day(
                    "A",
                    slot(sets = 4, MuscleGroup.BACK, rpe = HardSetConstants.RPE_THRESHOLD.toString())
                )
            ),
            rawBaselines = mapOf(MuscleGroup.BACK to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.BACK }.planned)
    }

    @Test
    fun `an unparseable target RPE counts rather than silently vanishing`() {
        val summary = buildVolumeSummary(
            days = listOf(day("A", slot(sets = 5, MuscleGroup.QUADS, rpe = ""))),
            rawBaselines = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(5, summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
    }


    @Test
    fun `a back-off slot plans the top set plus its back-offs, not the sets column`() {
        // LoggingRepository materialises one top set for a back-off slot and generates the back-offs on top from the strategy, so counting the sets column would report one hard set where three are done.
        val summary = buildVolumeSummary(
            days = listOf(day("A", backoffSlot(sets = 1, MuscleGroup.CHEST, backoffSetCount = 2))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `the sets column is ignored entirely once a slot has back-offs`() {
        // Same strategy, different column: both produce 1 + 2; if they drift, the figures no longer match.
        val counts = listOf(1, 5, 12).map { columnValue ->
            buildVolumeSummary(
                days = listOf(day("A", backoffSlot(sets = columnValue, MuscleGroup.BACK))),
                rawBaselines = mapOf(MuscleGroup.BACK to 14),
                hidden = emptySet(),
                restDaysRaw = 6,
                week = week(1.0f)
            ).rows.first { it.muscle == MuscleGroup.BACK }.planned
        }

        assertEquals(listOf(3, 3, 3), counts)
    }

    @Test
    fun `a strategy with no back-offs falls back to the sets column`() {
        // backoffSetCount = 0 means hasBackoffs is false in LoggingRepository too, so the column is authoritative again and the plain path must stay separate.
        val summary = buildVolumeSummary(
            days = listOf(day("A", backoffSlot(sets = 4, MuscleGroup.QUADS, backoffSetCount = 0))),
            rawBaselines = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
    }

    @Test
    fun `back-offs still count when the top set is planned below the threshold`() {
    // prescribedTopRpe floors the top set at RPE 7 when back-offs exist.

        val summary = buildVolumeSummary(
            days = listOf(
                day("A", backoffSlot(sets = 1, MuscleGroup.BICEPS, targetRpe = 6.0f, backoffSetCount = 2))
            ),
            rawBaselines = mapOf(MuscleGroup.BICEPS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.BICEPS }.planned)
    }

    @Test
    fun `a zero back-off percentage means no back-offs are generated`() {
        // LoggingRepository requires backoffPercentage > 0 as well as a non-zero count.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", backoffSlot(sets = 4, MuscleGroup.HAMSTRINGS, backoffPercentage = 0f))
            ),
            rawBaselines = mapOf(MuscleGroup.HAMSTRINGS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.HAMSTRINGS }.planned)
    }

    @Test
    fun `an unparseable strategy falls back to the sets column rather than vanishing`() {
        val broken = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            rpe = "9.0",
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            progressionStrategyJson = "{ not json at all"
        )
        val summary = buildVolumeSummary(
            days = listOf(day("A", broken)),
            rawBaselines = mapOf(MuscleGroup.SHOULDERS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.SHOULDERS }.planned)
    }


    @Test
    fun `a taper week lowers the target, not the planned sets`() {
        // Today generates the 4 declared sets; the taper shows in the target the sheet compares with, not in the sets column.
        val summary = buildVolumeSummary(
            days = listOf(day("A", slot(sets = 4, MuscleGroup.CHEST))),
            rawBaselines = mapOf(MuscleGroup.CHEST to 8),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(0.40f)
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(4, chest.planned)
        assertEquals(3, chest.chain.target)   // round(8 × 0.40)
    }

    @Test
    fun `an overreach week leaves the planned sets as written`() {
        val summary = buildVolumeSummary(
            days = listOf(day("A", slot(sets = 4, MuscleGroup.BACK))),
            rawBaselines = mapOf(MuscleGroup.BACK to 10),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.50f)
        )

        val back = summary.rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(4, back.planned)
        assertEquals(15, back.chain.target)    // round(10 × 1.50)
    }

    @Test
    fun `presets are not scaled by the block - the sheet adjusts the target instead`() {
        // Unscaled applies to both main lift and accessory; block default follows the week and ACC week 1 gives 1 top + 2 back-offs regardless of the sets column.
        val mainLift = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            rpe = "7.0",
            primaryMuscles = listOf(MuscleGroup.QUADS),
            progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
            progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
                ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 2, backoffPercentage = 0.85f)
            )
        )
        val accessory = slot(sets = 4, MuscleGroup.CALVES)
            .copy(progressionPreset = ProgressionPreset.STRAIGHT_SETS)

        val summary = buildVolumeSummary(
            days = listOf(day("A", mainLift, accessory)),
            rawBaselines = mapOf(MuscleGroup.QUADS to 8, MuscleGroup.CALVES to 5),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(0.40f)
        )

        assertEquals("the main lift keeps the week's top set and two back-offs", 3,
            summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
        assertEquals("the accessory keeps its four sets", 4,
            summary.rows.first { it.muscle == MuscleGroup.CALVES }.planned)
    }

    @Test
    fun `the clamp holds under explicit rotation - K1 correction`() {
        // The domain clamps the scaled product last, so the sheet never shows 41, which is outside the editor's 2..36.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(30, MuscleGroup.CHEST)),
                day("B", slot(0)), day("C", slot(0)), day("D", slot(0)), day("E", slot(0))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 36),
            hidden = emptySet(), restDaysRaw = 3, week = week(1.0f)
        )

        val chest = summary.rows.first { it.muscle == MuscleGroup.CHEST }
        assertEquals(36, chest.chain.target)   // round(36×1.14)=41 → clamp 36
        assertEquals(VolumeRowStatus.IN_BAND, chest.status)   // 30 in band(36)=28..44
    }

    @Test
    fun `rotation length comes from the shared derivation`() {
        // Auto (-1) must pad to a seven-day week exactly here as it does for the heatmap.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 4, MuscleGroup.QUADS)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = -1,
            week = week(1.0f)
        )

        assertEquals(3, summary.trainingDays)
        assertEquals(RotationCalculator.DEFAULT_LENGTH_DAYS, summary.rotationDays)
    }

    @Test
    fun `an empty day marked as rest day stays in the rotation instead of disappearing`() {
        val marked = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 4, MuscleGroup.QUADS)),
                WorkoutDayDraft(name = "Rest", isRestDay = true)
            ),
            rawBaselines = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(), restDaysRaw = -1, week = week(1.0f)
        )
        val unmarked = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 4, MuscleGroup.QUADS)),
                WorkoutDayDraft(name = "Rest")
            ),
            rawBaselines = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(), restDaysRaw = -1, week = week(1.0f)
        )

        assertEquals(1, marked.trainingDays)
        assertEquals(1, marked.restDays)
        assertEquals(2, marked.rotationDays)
        assertEquals(1, unmarked.trainingDays)
        assertEquals(RotationCalculator.DEFAULT_LENGTH_DAYS, unmarked.rotationDays)
    }

    @Test
    fun `the teaser counts off and not trained from the ledger`() {
        // 4 straight + 3 back-offs = 7 planned; CHEST in band, BACK under -> "7 sets · 1 off".
        val backOffSlot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            rpe = "9.0",
            primaryMuscles = listOf(MuscleGroup.BACK),
            progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
                ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 2, backoffPercentage = 0.85f)
            )
        )
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 4, MuscleGroup.CHEST), backOffSlot)
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14, MuscleGroup.BACK to 10),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )

        assertEquals(7, summary.totalPlannedSets)
        // 4 < 11 and 3 < 8, both under band -> "2 off".
        assertEquals("7 sets · 2 off", summary.teaser)
        assertFalse(summary.onTarget)
    }


    @Test
    fun `displayValue says on target when nothing is off`() {
        // 8 planned CHEST vs target 8 (7-day rotation, x1.00) in band; all other muscles hidden, so no off or not trained remain in the ledger.
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 8, MuscleGroup.CHEST)),
                day("B", slot(sets = 0)),
                day("C", slot(sets = 0)),
                day("D", slot(sets = 0)),
                day("E", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 8),
            hidden = MuscleGroup.entries.toSet() - MuscleGroup.CHEST,
            restDaysRaw = 3,
            week = week(1.0f)
        )
        assertEquals("8 sets · on target", summary.displayValue)
    }

    @Test
    fun `displayValue says baseline only when nothing is planned`() {
        // No exercises -> nothing planned -> "0 sets · baseline only" (not "0 sets · N not trained").
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 0)),
                day("B", slot(sets = 0))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 3,
            week = week(1.0f)
        )
        assertEquals(0, summary.totalPlannedSets)
        assertEquals("0 sets · baseline only", summary.displayValue)
    }

    @Test
    fun `displayValue counts off like the teaser when partially off`() {
        val summary = buildVolumeSummary(
            days = listOf(
                day("A", slot(sets = 2, MuscleGroup.CHEST))
            ),
            rawBaselines = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            week = week(1.0f)
        )
        assertEquals(summary.teaser, summary.displayValue)
    }
}
