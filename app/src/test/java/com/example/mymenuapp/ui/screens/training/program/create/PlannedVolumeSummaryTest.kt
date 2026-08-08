package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The program builder's planned-volume figures are the design-time half of a pair: the analytics
 * heatmap and the logging bar show what has actually been done over the same rotation. Both
 * halves have to be denominated the same way, or the two numbers cannot be read against each
 * other — which is exactly what went wrong before, in opposite directions.
 */
class PlannedVolumeSummaryTest {

    // Mirrors DatabaseModule's @Named("ironlog_json") provider — the polymorphic module is what
    // lets a stored strategy decode back to RpeAuto at all.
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

    private fun day(name: String, vararg slots: ExerciseSlotDraft) =
        WorkoutDayDraft(name = name, exercises = slots.toList().toImmutableList())

    /**
     * A plain accessory. The preset is explicit because ExerciseSlotDraft defaults to
     * HIT_STANDARD, which is a top-set-plus-back-offs progression and therefore a main lift —
     * exempt from the block's volume scaling. A fixture that left the default in place was
     * quietly testing a main lift while claiming to test an accessory.
     */
    private fun slot(sets: Int, vararg muscles: MuscleGroup, rpe: String = "9.0") =
        ExerciseSlotDraft(
            exerciseId = 1L,
            sets = sets.toString(),
            rpe = rpe,
            primaryMuscles = muscles.toList(),
            progressionPreset = ProgressionPreset.STRAIGHT_SETS
        )

    /** A slot whose progression generates back-offs, exactly as the logging side will read it. */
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
            restDaysRaw = 3,
            json = json,
            volumeMultiplier = 1.0f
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
            restDaysRaw = 2, // 5 + 2 = 7
            json = json,
            volumeMultiplier = 1.0f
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
            restDaysRaw = 3,
            json = json,
            volumeMultiplier = 1.0f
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
            restDaysRaw = 3,
            json = json,
            volumeMultiplier = 1.0f
        )

        val biceps = summary.rows.first { it.muscle == MuscleGroup.BICEPS }
        assertEquals(VolumeRowStatus.OVER, biceps.status)
    }

    // ── only work at RPE 7 or above counts, on both sides ───────────

    @Test
    fun `a set planned below the hard-set threshold is not counted`() {
        // The logged side only ever counted RPE 7 and up. Planning something as light work and
        // having it counted here would have shown as a shortfall in execution instead.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day(
                    "A",
                    slot(sets = 6, MuscleGroup.CHEST, rpe = "9.0"),
                    slot(sets = 6, MuscleGroup.CHEST, rpe = "6.0")
                )
            ),
            effectiveTargets = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 6, // 1 + 6 = a 7-day rotation
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(6, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a back-off planned at exactly the threshold still counts`() {
        // ProgressionEngine floors back-offs at HardSetConstants.RPE_THRESHOLD, and isHardSet
        // compares with >=, so the boundary case is the normal case for back-off work.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day(
                    "A",
                    slot(sets = 4, MuscleGroup.BACK, rpe = HardSetConstants.RPE_THRESHOLD.toString())
                )
            ),
            effectiveTargets = mapOf(MuscleGroup.BACK to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.BACK }.planned)
    }

    @Test
    fun `an unparseable target RPE counts rather than silently vanishing`() {
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", slot(sets = 5, MuscleGroup.QUADS, rpe = ""))),
            effectiveTargets = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(5, summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
    }

    // ── back-off sets are additional to the top set, not carved out of the column ───────────

    @Test
    fun `a back-off slot plans the top set plus its back-offs, not the sets column`() {
        // LoggingRepository materialises one top set for a back-off slot and generates the
        // back-offs on top of it, so the sets column is not what gets trained. Counting the
        // column reported one hard set where three will be done.
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", backoffSlot(sets = 1, MuscleGroup.CHEST, backoffSetCount = 2))),
            effectiveTargets = mapOf(MuscleGroup.CHEST to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `the sets column is ignored entirely once a slot has back-offs`() {
        // Same strategy, wildly different column: both produce 1 + 2. If this ever starts
        // tracking the column again, the two figures have drifted apart once more.
        val counts = listOf(1, 5, 12).map { columnValue ->
            buildPlannedVolumeSummary(
                days = listOf(day("A", backoffSlot(sets = columnValue, MuscleGroup.BACK))),
                effectiveTargets = mapOf(MuscleGroup.BACK to 14),
                hidden = emptySet(),
                restDaysRaw = 6,
                json = json,
                volumeMultiplier = 1.0f
            ).rows.first { it.muscle == MuscleGroup.BACK }.planned
        }

        assertEquals(listOf(3, 3, 3), counts)
    }

    @Test
    fun `a strategy with no back-offs falls back to the sets column`() {
        // backoffSetCount = 0 means hasBackoffs is false in LoggingRepository too, so the column
        // is authoritative again — the plain path must not be dragged into the back-off one.
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", backoffSlot(sets = 4, MuscleGroup.QUADS, backoffSetCount = 0))),
            effectiveTargets = mapOf(MuscleGroup.QUADS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(4, summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
    }

    @Test
    fun `back-offs still count when the top set is planned below the threshold`() {
        // ProgressionEngine floors back-off RPE at the threshold regardless of how light the top
        // set is, so a top set at RPE 6 drops out while its two back-offs remain real work.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", backoffSlot(sets = 1, MuscleGroup.BICEPS, targetRpe = 6.0f, backoffSetCount = 2))
            ),
            effectiveTargets = mapOf(MuscleGroup.BICEPS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(2, summary.rows.first { it.muscle == MuscleGroup.BICEPS }.planned)
    }

    @Test
    fun `a zero back-off percentage means no back-offs are generated`() {
        // LoggingRepository requires backoffPercentage > 0 as well as a non-zero count.
        val summary = buildPlannedVolumeSummary(
            days = listOf(
                day("A", backoffSlot(sets = 4, MuscleGroup.HAMSTRINGS, backoffPercentage = 0f))
            ),
            effectiveTargets = mapOf(MuscleGroup.HAMSTRINGS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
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
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", broken)),
            effectiveTargets = mapOf(MuscleGroup.SHOULDERS to 14),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(3, summary.rows.first { it.muscle == MuscleGroup.SHOULDERS }.planned)
    }

    // ── the block reaches the plan, not only the target ─────────────

    @Test
    fun `a taper week reduces the planned sets, not just the goal`() {
        // Peak week 2 at 0.40: four programmed accessory sets become two. Before this the plan
        // stayed at four while the target dropped to 40%, so the sheet reported a large overshoot
        // that the lifter could only fix by ignoring their own program.
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", slot(sets = 4, MuscleGroup.CHEST))),
            effectiveTargets = mapOf(MuscleGroup.CHEST to 8),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 0.40f
        )

        assertEquals(2, summary.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `an overreach week raises the planned sets`() {
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", slot(sets = 4, MuscleGroup.BACK))),
            effectiveTargets = mapOf(MuscleGroup.BACK to 10),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.50f
        )

        assertEquals(6, summary.rows.first { it.muscle == MuscleGroup.BACK }.planned)
    }

    @Test
    fun `a back-off slot is not scaled twice`() {
        // Back-off slots already follow the block through WeekConfig.backoffSets. Scaling them
        // here as well would move the same sets a second time.
        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", backoffSlot(sets = 1, MuscleGroup.QUADS, backoffSetCount = 2))),
            effectiveTargets = mapOf(MuscleGroup.QUADS to 8),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 1.50f
        )

        assertEquals("1 top + 2 back-offs, untouched by the multiplier", 3,
            summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
    }

    @Test
    fun `a main lift keeps its sets in a taper week that has stripped its back-offs`() {
        // Peak zeroes back-offs, so the slot no longer looks like a back-off slot at all. Without
        // the preset it would be read as an accessory and cut by 60% — the one exercise a peak
        // exists to keep intact.
        val mainLift = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "2",
            rpe = "9.0",
            primaryMuscles = listOf(MuscleGroup.QUADS),
            progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
            progressionStrategyJson = json.encodeToString<ProgressionStrategy>(
                ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 0, backoffPercentage = 0f)
            )
        )
        val accessory = slot(sets = 4, MuscleGroup.CALVES)
            .copy(progressionPreset = ProgressionPreset.STRAIGHT_SETS)

        val summary = buildPlannedVolumeSummary(
            days = listOf(day("A", mainLift, accessory)),
            effectiveTargets = mapOf(MuscleGroup.QUADS to 8, MuscleGroup.CALVES to 5),
            hidden = emptySet(),
            restDaysRaw = 6,
            json = json,
            volumeMultiplier = 0.40f
        )

        assertEquals("the main lift is untouched", 2,
            summary.rows.first { it.muscle == MuscleGroup.QUADS }.planned)
        assertEquals("the accessory tapers", 2,
            summary.rows.first { it.muscle == MuscleGroup.CALVES }.planned)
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
            restDaysRaw = -1,
            json = json,
            volumeMultiplier = 1.0f
        )

        assertEquals(3, summary.trainingDays)
        assertEquals(RotationCalculator.DEFAULT_LENGTH_DAYS, summary.rotationDays)
    }
}
