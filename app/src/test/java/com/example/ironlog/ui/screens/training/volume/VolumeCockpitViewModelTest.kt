package com.example.ironlog.ui.screens.training.volume

import androidx.lifecycle.SavedStateHandle
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.repository.AnalyticsRepository
import com.example.ironlog.data.repository.MuscleGroupTargetRepository
import com.example.ironlog.data.repository.MuscleVolumeStats
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.RotationSession
import com.example.ironlog.domain.TimeSource
import com.example.ironlog.domain.volume.ChainOperator
import com.example.ironlog.domain.volume.CyclePlan
import com.example.ironlog.domain.volume.DayInput
import com.example.ironlog.domain.volume.EffectiveWeeklyTarget
import com.example.ironlog.domain.volume.LedgerRow
import com.example.ironlog.domain.volume.ProgramVolumeInputs
import com.example.ironlog.domain.volume.SlotInput
import com.example.ironlog.domain.volume.VolumeChain
import com.example.ironlog.domain.volume.VolumeCockpitHost
import com.example.ironlog.domain.volume.VolumeRowStatus
import com.example.ironlog.testutil.MainDispatcherRule
import com.example.ironlog.ui.components.displayName
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// Persisted view state (week, expansion) in SavedStateHandle survives process death (new VM, same handle).
@OptIn(ExperimentalCoroutinesApi::class)
class VolumeCockpitViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val targetsRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)

    private val today = LocalDate.of(2026, 1, 13)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    @Before
    fun setUp() {
        // Called at construction (stateIn): an unstubbed Flow fails another test.
        every { targetsRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.BACK to 10)
        )
    }

    private fun vm(handle: SavedStateHandle = SavedStateHandle()) =
        VolumeCockpitViewModel(
            targetsRepository, testDispatcher, handle, analyticsRepository, timeSource
        )

    private class FakeHost(
        private val flow: Flow<ProgramVolumeInputs>,
        override val programId: Flow<Long?> = flowOf(null)
    ) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    // ACC week 1 as stored: the strategy is a snapshot of the program's active week.
    private val week1BlockDefaultJson =
        """{"type":"RpeAuto","targetRpe":7.0,"targetReps":8,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""

    // CHEST 13 planned (IN_BAND vs target 11), BACK 4 (UNDER) — enum order is not alphabetical.
    private fun sampleInputs() = ProgramVolumeInputs(
        days = listOf(DayInput(0, "Dag A", 0, false), DayInput(1, "Dag B", 1, false)),
        slots = listOf(
            SlotInput(1, 1, "Bænk", listOf(MuscleGroup.CHEST), null, "9.0", 12, 0),
            SlotInput(2, 2, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 4, 1)
        ),
        restDaysPerRotation = -1,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        hiddenMuscles = emptySet()
    )

    private fun collect(vm: VolumeCockpitViewModel, scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch { vm.state.collect {} }
        scope.launch { vm.rawBaselines.collect {} }
    }


    @Test
    fun `a restored week index is coerced into the cycle`() = runTest(testDispatcher) {
        val high = vm(SavedStateHandle(mapOf("vc_week" to 999)))
        assertEquals(CyclePlan.cycle.lastIndex, high.selectedWeekIndex.value)

        val low = vm(SavedStateHandle(mapOf("vc_week" to -5)))
        assertEquals(0, low.selectedWeekIndex.value)
    }

    @Test
    fun `selectWeek clamps and persists to the handle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val v = vm(handle)

        v.selectWeek(4)
        assertEquals(4, v.selectedWeekIndex.value)

        v.selectWeek(999)
        assertEquals(CyclePlan.cycle.lastIndex, v.selectedWeekIndex.value)

        v.selectWeek(-3)
        assertEquals(0, v.selectedWeekIndex.value)
        assertEquals(0, handle.get<Int>("vc_week"))
    }

    @Test
    fun `selecting week 3 plans that week's back-offs without moving the program week`() =
        runTest(testDispatcher) {
            val inputs = MutableStateFlow(
                ProgramVolumeInputs(
                    days = listOf(DayInput(0, "Dag A", 0, false)),
                    slots = listOf(
                        SlotInput(
                            slotId = 1, exerciseId = 1, exerciseName = "Bænk",
                            primaryMuscles = listOf(MuscleGroup.CHEST),
                            strategyJson = week1BlockDefaultJson, rpe = "7.0",
                            declaredSets = 1, dayId = 0, followsWeekConfig = true
                        )
                    ),
                    restDaysPerRotation = -1,
                    blockType = BlockType.ACCUMULATION,
                    weekInBlock = 1,
                    hiddenMuscles = emptySet()
                )
            )
            val v = vm()
            collect(v, backgroundScope)
            v.bind(FakeHost(inputs))
            advanceUntilIdle()

            fun chestPlanned() =
                v.state.value!!.rows.first { it.muscle == MuscleGroup.CHEST }.planned
            assertEquals(3, chestPlanned())                   // week 1: 1 top + 2 back-offs

            val week3 = CyclePlan.cycle.indexOfFirst {
                it.block == BlockType.ACCUMULATION && it.weekInBlock == 3
            }
            v.selectWeek(week3)
            advanceUntilIdle()

            assertEquals(4, chestPlanned())                   // week 3: 1 top + 3 back-offs
            assertEquals("week selection is view state, not a program save", 1, inputs.value.weekInBlock)
        }

    @Test
    fun `selecting INT week 3, Peak week 1, and Deload converts block-default backoffs to straight sets`() =
        runTest(testDispatcher) {
            val inputs = MutableStateFlow(
                ProgramVolumeInputs(
                    days = listOf(DayInput(0, "Dag A", 0, false)),
                    slots = listOf(
                        SlotInput(
                            slotId = 1, exerciseId = 1, exerciseName = "Bænk",
                            primaryMuscles = listOf(MuscleGroup.CHEST),
                            strategyJson = week1BlockDefaultJson, rpe = "7.0",
                            declaredSets = 1, dayId = 0, followsWeekConfig = true
                        )
                    ),
                    restDaysPerRotation = -1,
                    blockType = BlockType.ACCUMULATION,
                    weekInBlock = 1,
                    hiddenMuscles = emptySet()
                )
            )
            val v = vm()
            collect(v, backgroundScope)
            v.bind(FakeHost(inputs))
            advanceUntilIdle()

            fun chestPlanned() =
                v.state.value!!.rows.first { it.muscle == MuscleGroup.CHEST }.planned

            val int3 = CyclePlan.cycle.indexOfFirst {
                it.block == BlockType.INTENSIFICATION && it.weekInBlock == 3
            }
            v.selectWeek(int3)
            advanceUntilIdle()
            assertEquals("INT uge 3 must have 3 straight sets", 3, chestPlanned())

            val peak1 = CyclePlan.cycle.indexOfFirst {
                it.block == BlockType.PEAK && it.weekInBlock == 1
            }
            v.selectWeek(peak1)
            advanceUntilIdle()
            assertEquals("Peak uge 1 must have 3 straight sets", 3, chestPlanned())

            val peak2 = CyclePlan.cycle.indexOfFirst {
                it.block == BlockType.PEAK && it.weekInBlock == 2
            }
            v.selectWeek(peak2)
            advanceUntilIdle()
            assertEquals("Peak uge 2 must have 3 straight sets", 3, chestPlanned())

            val deload = CyclePlan.cycle.indexOfFirst {
                it.block == BlockType.DELOAD && it.weekInBlock == 1
            }
            v.selectWeek(deload)
            advanceUntilIdle()
            assertEquals("Deload baseRpe 6.5 counts 0 hard sets", 0, chestPlanned())
        }


    @Test
    fun `double tapping a muscle collapses it again`() = runTest(testDispatcher) {
        val v = vm()
        assertNull(v.expandedMuscle.value)

        v.toggleExpanded(MuscleGroup.CHEST)
        assertEquals(MuscleGroup.CHEST, v.expandedMuscle.value)

        v.toggleExpanded(MuscleGroup.CHEST)   // second tap reads the source, not a stale flow
        assertNull(v.expandedMuscle.value)
    }


    @Test
    fun `ledger rows are always alphabetical by displayed muscle name`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(sampleInputs())))
        advanceUntilIdle()

        val names = v.state.value!!.rows.map { it.muscle.displayName() }
        assertEquals(names.sorted(), names)
        assertEquals(listOf("Back", "Chest"), names.filter { it == "Back" || it == "Chest" }) // enum: CHEST before BACK
    }


    @Test
    fun `state is null until bind`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)
        advanceUntilIdle()
        assertNull(v.state.value)
    }

    // The rotation follows the day list (restDaysInList wins over restDaysPerRotation), so the cockpit needs the list's count to lock the rest-days stepper.
    @Test
    fun `state carries the rest days from the day list`() = runTest(testDispatcher) {
        val inputs = MutableStateFlow(
            sampleInputs().copy(
                days = sampleInputs().days + listOf(
                    DayInput(7, "Hvile A", 7, true),
                    DayInput(8, "Hvile B", 8, true)
                ),
                restDaysPerRotation = 3
            )
        )
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(inputs))
        advanceUntilIdle()

        val state = v.state.value!!
        assertEquals(2, state.restDaysInList)
        assertEquals(4, state.rotationDays)   // 2 training days + the list's 2, not + 3
    }

    @Test
    fun `delta always compares to week 1 of the cycle`() = runTest(testDispatcher) {
        val inputs = MutableStateFlow(sampleInputs())
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(inputs))
        advanceUntilIdle()

        val week1 = v.state.value!!.delta
        assertNotNull(week1)
        assertEquals(0, week1!!.setDelta)                     // week 0 IS Week 1
        assertEquals(CyclePlan.cycle.first().multiplier, week1.week1Multiplier, 0f)
        assertEquals(week1.totalTargets, week1.week1Total)

        v.selectWeek(1)   // ACC week 2
        advanceUntilIdle()

        val delta = v.state.value!!.delta
        assertNotNull(delta)
        assertEquals(delta!!.totalTargets - delta.week1Total, delta.setDelta)
        assertEquals(week1.week1Total, delta.week1Total)      // the reference does not move
    }

    @Test
    fun `week1 reference stays constant across all weeks`() = runTest(testDispatcher) {
        val inputs = MutableStateFlow(sampleInputs())
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(inputs))
        advanceUntilIdle()

        val first = v.state.value!!.delta!!
        for (week in 1 until CyclePlan.cycle.size) {
            v.selectWeek(week)
            advanceUntilIdle()
            val delta = v.state.value!!.delta!!
            assertEquals("uge $week ændrede week1Total", first.week1Total, delta.week1Total)
            assertEquals(CyclePlan.cycle.first().multiplier, delta.week1Multiplier, 0f)
            assertEquals(delta.totalTargets - delta.week1Total, delta.setDelta)
        }
    }


    // Two rotations: 1-7 January and 8-13 January (in progress).
    private fun twoRotations() = listOf(
        RotationSession(LocalDate.of(2026, 1, 1), 1),
        RotationSession(LocalDate.of(2026, 1, 3), 2),
        RotationSession(LocalDate.of(2026, 1, 8), 1),
        RotationSession(LocalDate.of(2026, 1, 10), 2)
    )

    private fun stubVolumeByRotationStart() {
        every { analyticsRepository.getCompletedSessionDays(42L, any()) } returns
            flowOf(twoRotations())
        every { analyticsRepository.getMuscleVolume(any(), any()) } answers {
            val hardSets = if (firstArg<LocalDate>() == LocalDate.of(2026, 1, 1)) 6 else 3
            flowOf(listOf(MuscleVolumeStats(MuscleGroup.CHEST, hardSets, hardSets, 0.0)))
        }
    }

    @Test
    fun `actual counts hard sets in the selected week`() = runTest(testDispatcher) {
        stubVolumeByRotationStart()

        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(sampleInputs()), programId = flowOf(42L)))
        advanceUntilIdle()

        // Week 1 is the program's current week: the ongoing rotation, not the previous one.
        assertEquals(3, v.state.value!!.actualByMuscle?.get(MuscleGroup.CHEST))
    }

    @Test
    fun `selecting an earlier week asks for that week's rotation`() = runTest(testDispatcher) {
        stubVolumeByRotationStart()

        val v = vm()
        collect(v, backgroundScope)
        // The program's current week is ACC week 3 (index 2); the strip's week 2 is the rotation before.
        v.bind(
            FakeHost(
                MutableStateFlow(sampleInputs().copy(weekInBlock = 3)),
                programId = flowOf(42L)
            )
        )
        advanceUntilIdle()
        assertEquals(2, v.selectedWeekIndex.value)
        assertEquals(3, v.state.value!!.actualByMuscle?.get(MuscleGroup.CHEST))

        v.selectWeek(1)
        advanceUntilIdle()

        assertEquals(6, v.state.value!!.actualByMuscle?.get(MuscleGroup.CHEST))
    }

    @Test
    fun `a future week has no actual volume`() = runTest(testDispatcher) {
        every { analyticsRepository.getCompletedSessionDays(7L, any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(
            listOf(MuscleVolumeStats(MuscleGroup.CHEST, 3, 3, 0.0))
        )

        val v = vm()
        collect(v, backgroundScope)
        v.bind(
            FakeHost(
                MutableStateFlow(sampleInputs().copy(weekInBlock = 3)),
                programId = flowOf(7L)
            )
        )
        advanceUntilIdle()

        v.selectWeek(3)   // ACC week 4 follows the program's ACC week 3
        advanceUntilIdle()

        assertNull(v.state.value!!.actualByMuscle)
        verify(exactly = 0) {
            analyticsRepository.getMuscleVolume(match { it.isAfter(today) }, any())
        }
    }

    @Test
    fun `no program id means no actual volume`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(sampleInputs())))
        advanceUntilIdle()

        assertNull(v.state.value!!.actualByMuscle)
        verify(exactly = 0) { analyticsRepository.getCompletedSessionDays(any(), any()) }
    }

    @Test
    fun `a program saved after bind shows its actuals without rebinding`() = runTest(testDispatcher) {
        every { analyticsRepository.getCompletedSessionDays(7L, any()) } returns flowOf(
            listOf(RotationSession(LocalDate.of(2026, 1, 8), 1))
        )
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(
            listOf(MuscleVolumeStats(MuscleGroup.CHEST, 5, 5, 0.0))
        )
        val programId = MutableStateFlow<Long?>(null)

        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(sampleInputs()), programId = programId))
        advanceUntilIdle()
        assertNull(v.state.value!!.actualByMuscle)

        programId.value = 7L
        advanceUntilIdle()

        assertEquals(5, v.state.value!!.actualByMuscle?.get(MuscleGroup.CHEST))
    }


    // 7 training days + 7 rest days = 14 days per rotation; today is day 1 in the newest.
    private fun fourteenDayProgram() = ProgramVolumeInputs(
        days = (0..6).map { DayInput(it.toLong(), "Dag ${it + 1}", it, false) },
        slots = (0..6).map { day ->
            SlotInput(
                slotId = day + 1L, exerciseId = 1, exerciseName = "Bænk",
                primaryMuscles = listOf(MuscleGroup.CHEST), strategyJson = null,
                rpe = "9.0", declaredSets = 1, dayId = day.toLong()
            )
        },
        restDaysPerRotation = 7,
        blockType = BlockType.DELOAD,
        weekInBlock = 1,
        hiddenMuscles = emptySet()
    )

    // 100 days of data; the oldest rotation starts 95 days back — 11 days after the next.
    private fun hundredDaysOfRotations(): List<RotationSession> {
        val starts = (0..6).map { today.minusDays(14L * it) } +
            listOf(today.minusDays(95), today.minusDays(100))
        return starts
            .flatMap { start ->
                listOf(RotationSession(start, 0), RotationSession(start.plusDays(2), 1))
            }
            .distinct()
            .filter { !it.date.isAfter(today) }
            .sortedBy { it.date }
    }

    @Test
    fun `the deepest week in the strip counts its whole rotation 126 days back`() =
        runTest(testDispatcher) {
            val sessions = hundredDaysOfRotations()
            every { analyticsRepository.getCompletedSessionDays(42L, any()) } answers {
                val since = secondArg<LocalDate>()
                flowOf(sessions.filter { !it.date.isBefore(since) })
            }
            every { analyticsRepository.getMuscleVolume(any(), any()) } answers {
                val hardSets = if (firstArg<LocalDate>() == LocalDate.of(2025, 10, 10)) 6 else 3
                flowOf(listOf(MuscleVolumeStats(MuscleGroup.CHEST, hardSets, hardSets, 0.0)))
            }

            val v = vm()
            collect(v, backgroundScope)
            v.bind(
                FakeHost(MutableStateFlow(fourteenDayProgram()), programId = flowOf(42L))
            )
            advanceUntilIdle()
            assertEquals(CyclePlan.cycle.lastIndex, v.selectedWeekIndex.value)

            v.selectWeek(2)   // seven rotations back: the oldest lies outside 90 days
            advanceUntilIdle()

            assertEquals(6, v.state.value!!.actualByMuscle?.get(MuscleGroup.CHEST))
            verify {
                analyticsRepository.getMuscleVolume(
                    LocalDate.of(2025, 10, 10), LocalDate.of(2025, 10, 20)
                )
            }
            verify {
                analyticsRepository.getCompletedSessionDays(42L, LocalDate.of(2025, 9, 9))
            }
        }


    @Test
    fun `an empty day is not a training day in the cockpit either`() = runTest(testDispatcher) {
        val withEmptyDay = sampleInputs().copy(
            days = listOf(DayInput(0, "Dag A", 0, false), DayInput(1, "Tom", 1, false)),
            slots = listOf(
                SlotInput(1, 1, "Bænk", listOf(MuscleGroup.CHEST), null, "9.0", 12, 0)
            )
        )

        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(withEmptyDay)))
        advanceUntilIdle()

        // Same definition as the builder's sheet: the empty day is not counted.
        assertEquals(1, v.state.value!!.trainingDaysPerRotation)
        assertEquals(7, v.state.value!!.rotationDays)
    }

    @Test
    fun `in band excludes muscles without planned volume`() {
        val counted = ledgerRow(MuscleGroup.CHEST, planned = 8, VolumeRowStatus.IN_BAND)
        val unplanned = ledgerRow(MuscleGroup.BACK, planned = 0, VolumeRowStatus.IN_BAND)

        assertEquals(1, listOf(counted, unplanned).inBandCount())
    }

    private fun ledgerRow(muscle: MuscleGroup, planned: Int, status: VolumeRowStatus) = LedgerRow(
        muscle = muscle,
        baseline = 8,
        isDefaultBaseline = true,
        chain = VolumeChain(
            baseline = 8,
            factors = emptyList(),
            rawProduct = 8f,
            target = 8,
            operator = ChainOperator.EXACT,
            clampVerdict = EffectiveWeeklyTarget.ClampVerdict.NONE
        ),
        planned = planned,
        suppliers = emptyList(),
        status = status,
        deltaPercent = 0
    )


    @Test
    fun `retryBaselines recovers from an error in targetRepository`() = runTest(testDispatcher) {
        every { targetsRepository.getAllTargetsFlow() } returns flow {
            throw RuntimeException("Target repository failed")
        }
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(MutableStateFlow(sampleInputs())))
        advanceUntilIdle()

        assertTrue(v.state.value!!.hasError)

        every { targetsRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.BACK to 10)
        )
        v.retryBaselines()
        advanceUntilIdle()

        assertFalse(v.state.value!!.hasError)
    }

    @Test
    fun `slotUiKey propagates through PlannedVolumeCalculator into Supplier`() =
        runTest(testDispatcher) {
            val inputs = ProgramVolumeInputs(
                days = listOf(DayInput(10L, "Push", 0, false)),
                slots = listOf(
                    SlotInput(
                        slotId = 50L,
                        exerciseId = 1L,
                        exerciseName = "Bench",
                        primaryMuscles = listOf(MuscleGroup.CHEST),
                        strategyJson = null,
                        rpe = "8.5",
                        declaredSets = 4,
                        dayId = 10L,
                        slotUiKey = -7L
                    )
                ),
                restDaysPerRotation = -1,
                blockType = BlockType.ACCUMULATION,
                weekInBlock = 1,
                hiddenMuscles = emptySet()
            )
            val v = vm()
            collect(v, backgroundScope)
            v.bind(FakeHost(MutableStateFlow(inputs)))
            advanceUntilIdle()

            val supplier = v.state.value!!.rows.first { it.muscle == MuscleGroup.CHEST }.suppliers.single()
            assertEquals(50L, supplier.slotId)
            assertEquals(-7L, supplier.slotUiKey)
        }

    @Test
    fun `unbind cancels host collection and bind clamps out-of-range weekInBlock`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(sampleInputs().copy(weekInBlock = 99))
            val v = vm()
            collect(v, backgroundScope)
            v.bind(FakeHost(flow))
            advanceUntilIdle()

            assertTrue(v.selectedWeekIndex.value in CyclePlan.cycle.indices)
            val initialChest = v.state.value!!.rows.first { it.muscle == MuscleGroup.CHEST }.planned
            assertEquals(12, initialChest)

            v.unbind()
            flow.value = sampleInputs().copy(
                slots = listOf(
                    SlotInput(1, 1, "Bænk", listOf(MuscleGroup.CHEST), null, "9.0", 20, 0)
                )
            )
            advanceUntilIdle()

            assertEquals(12, v.state.value!!.rows.first { it.muscle == MuscleGroup.CHEST }.planned)
        }
}
