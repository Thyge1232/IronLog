package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T3/T6/Gate2Port: rotationsfaktor, kreditering og legacy-portens 1:1-adfærd. */
class PlannedVolumeCalculatorTest {

    // Samme konfiguration som DatabaseModule's @Named("ironlog_json") — strategi-fixtures
    // skal kunne afkode tilbage til den gemte subtype for at ligne databasen.
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        serializersModule = SerializersModule {
            polymorphic(ProgressionStrategy::class) {
                subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
                subclass(
                    ProgressionStrategy.DoubleProgression::class,
                    ProgressionStrategy.DoubleProgression.serializer()
                )
            }
        }
    }

    private fun slot(
        id: Long,
        dayId: Long,
        muscles: List<MuscleGroup>,
        sets: Int,
        rpe: String = "9.0",
        strategyJson: String? = null,
        name: String = "Exercise $id"
    ) = SlotInput(
        slotId = id, exerciseId = id, exerciseName = name, primaryMuscles = muscles,
        strategyJson = strategyJson, rpe = rpe, declaredSets = sets, dayId = dayId
    )

    private fun trainingDays(n: Int, prefix: Long = 0) =
        (0 until n).map { DayInput(prefix + it, "Day $it", it, isRestDay = false) }

    private fun inputs(days: List<DayInput>, slots: List<SlotInput>, hidden: Set<MuscleGroup> = emptySet()) =
        ProgramVolumeInputs(
            days = days, slots = slots, restDaysPerRotation = -1,
            blockType = BlockType.ACCUMULATION, weekInBlock = 1, hiddenMuscles = hidden
        )

    private fun ledger(
        inputs: ProgramVolumeInputs,
        baselines: Map<MuscleGroup, Int> = emptyMap(),
        week: CycleWeek = CyclePlan.cycle.first()
    ): List<LedgerRow> = PlannedVolumeCalculator.computeLedger(inputs, baselines, week)

    // ── T3: kæde og target ser samme rotationsfaktor ─────────────────────────

    @Test
    fun `chain and target see the same rotation factor`() {
        // 5 træningsdage + 1 hviledag i listen, auto → length 6 → Rot 0.86 i BEGGE led.
        // Baseline 25 er valgt så produktet DISKRIMINERER rundingen: 25×1.10×0.86 = 23.65 →
        // round 24, floor/trunc 23 — testen fanger et round→floor-skift.
        val days = trainingDays(5) + DayInput(99, "Rest", 5, isRestDay = true)
        val inp = inputs(
            days = days,
            slots = listOf(slot(1, 0, listOf(MuscleGroup.QUADS), sets = 8))
        )
        val week = CyclePlan.cycle.first()
        val row = ledger(inp, mapOf(MuscleGroup.QUADS to 25), week)
            .first { it.muscle == MuscleGroup.QUADS }

        val rot = row.chain.factors.first { it.label == "Rot" }
        assertEquals(0.86f, rot.value)
        assertTrue(row.chain.factors.any { it.label == "Block" && it.value == week.multiplier })

        // Ingen clamp: target == round(base × mult × 0.86) — kæden og target kan
        // per konstruktion ikke modtage forskellige faktorer.
        val expected = Math.round(25 * week.multiplier * 0.86f)
        assertEquals(24, expected)                      // 23.65 → 24 (ikke 23)
        assertEquals(expected, row.chain.target)
        assertEquals(8, row.planned)                    // uskaleret: de 8 deklarerede sæt
    }

    @Test
    fun `the plan stays unscaled while the target follows the block multiplier`() {
        val inp = inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 4)))
        val week1 = ledger(inp, week = CycleWeek(0, BlockType.ACCUMULATION, 1, 1.10f, 7.5f))
            .first { it.muscle == MuscleGroup.CHEST }
        val week3 = ledger(inp, week = CycleWeek(2, BlockType.ACCUMULATION, 3, 1.40f, 7.5f))
            .first { it.muscle == MuscleGroup.CHEST }

        assertEquals(4, week1.planned)                  // Today genererer de 4 deklarerede sæt
        assertEquals(4, week3.planned)                  // blokmultiplikatoren rammer kun målet
        assertEquals(9, week1.chain.target)             // round(8 × 1.10)
        assertEquals(11, week3.chain.target)            // round(8 × 1.40) = 11
    }

    @Test
    fun `a taper week does not zero a one-set slot`() {
        val inp = inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.QUADS), sets = 1)))
        val peakWeek2 = ledger(inp, week = CycleWeek(8, BlockType.PEAK, 2, 0.40f, 9.0f))
            .first { it.muscle == MuscleGroup.QUADS }

        assertEquals(1, peakWeek2.planned)              // uskaleret: 1 deklareret sæt, også ved ×0.40
    }

    // ── T6: kreditering (D5) ─────────────────────────────────────────────────

    @Test
    fun `an exercise without primary muscles credits CORE`() {
        val rows = ledger(inputs(trainingDays(1), listOf(slot(1, 0, emptyList(), sets = 4))))
        val core = rows.first { it.muscle == MuscleGroup.CORE }
        assertEquals(4, core.planned)
        assertEquals(1, core.suppliers.size)
        assertEquals("Exercise 1", core.suppliers.first().exerciseName)
    }

    @Test
    fun `credit follows the primary muscles - a full set for each`() {
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS), sets = 3)))
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
        assertEquals(3, rows.first { it.muscle == MuscleGroup.TRICEPS }.planned)
        assertEquals(1, rows.first { it.muscle == MuscleGroup.TRICEPS }.suppliers.size)
    }

    @Test
    fun `every non-hidden muscle gets a row - zero planned and no suppliers when absent`() {
        val rows = ledger(inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 2))))
        assertEquals(MuscleGroup.entries.size, rows.size)
        val back = rows.first { it.muscle == MuscleGroup.BACK }
        assertEquals(0, back.planned)
        assertTrue(back.suppliers.isEmpty())
    }

    @Test
    fun `hidden muscles are excluded from rows and credits`() {
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST, MuscleGroup.BACK), sets = 4)),
                hidden = setOf(MuscleGroup.BACK))
        )
        assertEquals(MuscleGroup.entries.size - 1, rows.size)
        assertTrue(rows.none { it.muscle == MuscleGroup.BACK })
        assertEquals(4, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a slot on a rest day is not counted`() {
        val restOnly = listOf(DayInput(1, "Rest", 0, isRestDay = true))
        val rows = ledger(inputs(restOnly, listOf(slot(1, 1, listOf(MuscleGroup.CHEST), sets = 4))))
        assertEquals(0, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    // ── Gate2Port: porten arver legacy-kroppens adfærd 1:1 ───────────────────

    @Test
    fun `a back-off slot counts generated sets not the column`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val rows = ledger(inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, strategyJson = strategy))))
        assertEquals(3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a set below the hard threshold is not counted`() {
        val rows = ledger(inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 6, rpe = "6.0"))))
        assertEquals(0, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `back-off slots ignore the block multiplier`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 9f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val week3 = CycleWeek(2, BlockType.ACCUMULATION, 3, 1.40f, 7.5f)
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, strategyJson = strategy))),
            week = week3
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)   // 1 top + 2 back-offs
    }

    @Test
    fun `a legacy top set below the threshold is floored so the top set still counts`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 6f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.BICEPS), sets = 1, rpe = "6.0", strategyJson = strategy)))
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.BICEPS }.planned)   // 1 top + 2 back-offs
    }

    @Test
    fun `a legacy RPE 6_5 top set with back-offs counts three sets like the engine prescribes`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 6.5f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "6.5", strategyJson = strategy)))
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    // K3:DATA-10
    @Test
    fun `a legacy strategy row without type still plans its back-offs`() {
        val legacy = """{"targetRpe":6.0,"targetReps":8,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.BICEPS), sets = 1, rpe = "6.0", strategyJson = legacy)))
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.BICEPS }.planned)   // floored top + 2 back-offs
    }

    // K3:DATA-11
    @Test
    fun `a double progression target rpe overrides the slot's rpe`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.DoubleProgression(targetRpe = 6f, smallestIncrementKg = 2.5f)
        )
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 4, rpe = "9.0", strategyJson = strategy)))
        )
        assertEquals(0, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `an unparseable strategy falls back to the sets column`() {
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.SHOULDERS), sets = 3, strategyJson = "{ not json at all")))
        )
        assertEquals(3, rows.first { it.muscle == MuscleGroup.SHOULDERS }.planned)
    }

    @Test
    fun `an unparseable rpe counts rather than silently vanishing`() {
        val rows = ledger(inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.QUADS), sets = 5, rpe = ""))))
        assertEquals(5, rows.first { it.muscle == MuscleGroup.QUADS }.planned)   // uskaleret: 5 deklarerede sæt
    }

    @Test
    fun `a block-default slot takes the selected week's back-offs`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val blockDefault = slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "7.0", strategyJson = strategy)
            .copy(followsWeekConfig = true)
        val custom = slot(2, 1, listOf(MuscleGroup.QUADS), sets = 1, rpe = "7.0", strategyJson = strategy)
        val week3 = CycleWeek(2, BlockType.ACCUMULATION, 3, 1.40f, 7.5f)

        val rows = ledger(inputs(trainingDays(2), listOf(blockDefault, custom)), week = week3)

        assertEquals(4, rows.first { it.muscle == MuscleGroup.CHEST }.planned)   // 1 top + 3 back-offs
        assertEquals(3, rows.first { it.muscle == MuscleGroup.QUADS }.planned)   // gemt JSON: 2 back-offs
    }

    @Test
    fun `a block-default slot without back-offs keeps its one declared set`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 0, backoffPercentage = 0f)
        )
        val blockDefault = slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "7.0", strategyJson = strategy)
            .copy(followsWeekConfig = true)
        val intWeek3 = CycleWeek(6, BlockType.INTENSIFICATION, 3, 0.90f, 9.0f)

        val rows = ledger(inputs(trainingDays(1), listOf(blockDefault)), week = intWeek3)

        assertEquals(1, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a double progression slot counts its declared sets`() {
        val strategyJson = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.DoubleProgression(
                minReps = 8, maxReps = 12, targetRpe = 8f, smallestIncrementKg = 2.5f
            )
        )
        val rows = ledger(
            inputs(trainingDays(1), listOf(slot(1, 0, listOf(MuscleGroup.CHEST), sets = 4, rpe = "8.0", strategyJson = strategyJson)))
        )
        assertEquals(4, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a block-default slot scrubbed to Intensification week 3 converts to straight sets`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val blockDefault = slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "7.0", strategyJson = strategy)
            .copy(followsWeekConfig = true)
        val intWeek3 = CycleWeek(6, BlockType.INTENSIFICATION, 3, 0.90f, 9.0f)

        val rows = ledger(inputs(trainingDays(1), listOf(blockDefault)), week = intWeek3)

        assertEquals("1 top set + 2 back-offs must become 3 straight sets in INT week 3", 3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a block-default slot scrubbed to Peak week 1 converts to straight sets`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val blockDefault = slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "7.0", strategyJson = strategy)
            .copy(followsWeekConfig = true)
        val peakWeek1 = CycleWeek(7, BlockType.PEAK, 1, 0.55f, 8.5f)

        val rows = ledger(inputs(trainingDays(1), listOf(blockDefault)), week = peakWeek1)

        assertEquals("1 top set + 2 back-offs must become 3 straight sets in Peak week 1", 3, rows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }

    @Test
    fun `a block-default slot scrubbed to Peak week 2 converts to straight sets and Deload counts 0 hard sets`() {
        val strategy = json.encodeToString<ProgressionStrategy>(
            ProgressionStrategy.RpeAuto(targetRpe = 7f, backoffSetCount = 2, backoffPercentage = 0.85f)
        )
        val blockDefault = slot(1, 0, listOf(MuscleGroup.CHEST), sets = 1, rpe = "7.0", strategyJson = strategy)
            .copy(followsWeekConfig = true)
        val peakWeek2 = CycleWeek(8, BlockType.PEAK, 2, 0.40f, 9.0f)
        val deloadWeek = CycleWeek(9, BlockType.DELOAD, 1, 0.50f, 6.5f)

        val peakRows = ledger(inputs(trainingDays(1), listOf(blockDefault)), week = peakWeek2)
        val deloadRows = ledger(inputs(trainingDays(1), listOf(blockDefault)), week = deloadWeek)

        assertEquals("1 top set + 2 back-offs must become 3 straight sets in Peak week 2", 3, peakRows.first { it.muscle == MuscleGroup.CHEST }.planned)
        assertEquals("Deload baseRpe 6.5 is below RPE 7 threshold so planned hard sets are 0", 0, deloadRows.first { it.muscle == MuscleGroup.CHEST }.planned)
    }
}
