package com.example.mymenuapp.ui.screens.training.volume

import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * T10 (view-state): VolumeCockpitViewModel's persisted tilstand bor i SavedStateHandle —
 * disse tests beviser at uge/mode/expansion overlever process-død (ny VM over samme handle).
 * Frysemaskinen (FOLD/SURFACE/FROZEN) og baseline-undo er slettet i FUS-9b — BaselinesFold
 * er erstattet af den hostede MuscleTargetEditorSheet (FUS-3), som ejer sin egen discard-guard.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VolumeCockpitViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val targetsRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)

    @Before
    fun setUp() {
        // Regel 10: kaldes ved konstruktion (stateIn) — en u-stubbet Flow fejler en ANDEN test.
        every { targetsRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.BACK to 10)
        )
    }

    private fun vm(handle: SavedStateHandle = SavedStateHandle()) =
        VolumeCockpitViewModel(targetsRepository, testDispatcher, handle)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    /** CHEST 12 planlagt (IN_BAND mod target 11), BACK 4 (UNDER) — FOCUS-sortering ≠ frossen. */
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

    // ── T10: uge ─────────────────────────────────────────────────────────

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

    // ── T10: expansion ────────────────────────────────────────────────────

    @Test
    fun `double tapping a muscle collapses it again`() = runTest(testDispatcher) {
        val v = vm()
        assertNull(v.expandedMuscle.value)

        v.toggleExpanded(MuscleGroup.CHEST)
        assertEquals(MuscleGroup.CHEST, v.expandedMuscle.value)

        v.toggleExpanded(MuscleGroup.CHEST)   // andet tryk læser kilden — ikke en forældet flow
        assertNull(v.expandedMuscle.value)
    }

    // ── T10: view-mode ────────────────────────────────────────────────────

    @Test
    fun `view mode survives a new viewmodel on the same handle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val v = vm(handle)
        assertEquals(VolumeCockpitViewModel.ViewMode.FOCUS, v.viewMode.value)

        v.setViewMode(VolumeCockpitViewModel.ViewMode.OVERBLIK)

        val v2 = vm(handle)   // process-død: samme handle, ny VM
        assertEquals(VolumeCockpitViewModel.ViewMode.OVERBLIK, v2.viewMode.value)
    }

    // ── State ─────────────────────────────────────────────────────────────

    @Test
    fun `state is null until bind`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)
        advanceUntilIdle()
        assertNull(v.state.value)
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
        assertEquals(0, week1!!.setDelta)                     // uge 0 ER Week 1
        assertEquals(CyclePlan.cycle.first().multiplier, week1.week1Multiplier, 0f)
        assertEquals(week1.totalTargets, week1.week1Total)

        v.selectWeek(1)   // ACC uge 2
        advanceUntilIdle()

        val delta = v.state.value!!.delta
        assertNotNull(delta)
        assertEquals(delta!!.totalTargets - delta.week1Total, delta.setDelta)
        assertEquals(week1.week1Total, delta.week1Total)      // referencen flytter sig ikke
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
}
