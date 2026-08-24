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
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * T7 (frysemaskine) + T10 (view-state): VolumeCockpitViewModel's persisted tilstand bor i
 * SavedStateHandle — disse tests beviser at FOLD/SURFACE/FROZEN/uge/mode/expansion overlever
 * process-død (ny VM over samme handle), og at frysningen faktisk styrer rækkefølgen i state.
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

    // ── T7: frysemaskinen ─────────────────────────────────────────────────

    @Test
    fun `entering baseline editing freezes fold surface and order`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val v = vm(handle)

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.QUADS))
        assertTrue(v.baselinesOpen.value)
        assertEquals(VolumeCockpitViewModel.EditSurface.BASELINES, v.editSurface.value)

        val v2 = vm(handle)   // process-død: frysningen overlever
        assertTrue(v2.baselinesOpen.value)
        assertEquals(VolumeCockpitViewModel.EditSurface.BASELINES, v2.editSurface.value)
    }

    @Test
    fun `exiting releases fold surface and freeze symmetrically`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val v = vm(handle)

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST))
        v.exitBaselinesEditing()

        assertFalse(v.baselinesOpen.value)
        assertEquals(VolumeCockpitViewModel.EditSurface.NONE, v.editSurface.value)

        val v2 = vm(handle)   // intet spor af frysningen i en ny VM
        assertFalse(v2.baselinesOpen.value)
        assertEquals(VolumeCockpitViewModel.EditSurface.NONE, v2.editSurface.value)
    }

    @Test
    fun `the frozen order wins over focus sorting`() = runTest(testDispatcher) {
        val inputs = MutableStateFlow(sampleInputs())
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(inputs))
        advanceUntilIdle()

        // Uden frysning: FOCUS sorterer ikke-IN_BAND først (alle 0-planlagte med −100 %,
        // så BACK −64 %, derefter CHEST — den eneste IN_BAND-række — til sidst).
        val before = v.state.value!!.rows
        assertNotEquals(MuscleGroup.CHEST, before.first().muscle)
        assertEquals(MuscleGroup.CHEST, before.last().muscle)

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST, MuscleGroup.BACK))
        advanceUntilIdle()

        val frozen = v.state.value!!.rows
        assertEquals(MuscleGroup.CHEST, frozen.first().muscle)
        assertEquals(MuscleGroup.BACK, frozen[1].muscle)
    }

    @Test
    fun `muscles missing from the frozen order sort last never first`() = runTest(testDispatcher) {
        val inputs = MutableStateFlow(sampleInputs())
        val v = vm()
        collect(v, backgroundScope)
        v.bind(FakeHost(inputs))
        advanceUntilIdle()

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST))   // kun CHEST kendt
        advanceUntilIdle()

        val rows = v.state.value!!.rows
        assertEquals(MuscleGroup.CHEST, rows.first().muscle)
        assertTrue(rows.indexOfFirst { it.muscle == MuscleGroup.BACK } > 0)
    }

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

    // ── Undo på baselines (PR 3 — D7-revision, ejer-godkendt) ───────────────

    @Test
    fun `setBaseline records the session original for undo`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)          // rawBaselines skal være samlet før snapshot
        advanceUntilIdle()
        val saves = mutableListOf<Map<MuscleGroup, Int>>()
        coEvery { targetsRepository.saveTargets(capture(saves)) } just Runs

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST, MuscleGroup.BACK))
        v.setBaseline(MuscleGroup.CHEST, 14)

        val undo = v.baselineUndo.value
        assertNotNull(undo)
        assertEquals(MuscleGroup.CHEST, undo!!.muscle)
        assertEquals(10, undo.originalValue)   // sessions-originalen fra setUp's stub
    }

    @Test
    fun `undo restores the session original not the last step`() = runTest(testDispatcher) {
        val v = vm()
        collect(v, backgroundScope)
        advanceUntilIdle()
        val saves = mutableListOf<Map<MuscleGroup, Int>>()
        coEvery { targetsRepository.saveTargets(capture(saves)) } just Runs

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST))
        v.setBaseline(MuscleGroup.CHEST, 12)
        v.setBaseline(MuscleGroup.CHEST, 15)
        v.setBaseline(MuscleGroup.CHEST, 18)
        v.undoBaseline()

        // Tre hurtige trin → én undo hele vejen tilbage til 10, ikke til 15.
        assertEquals(10, saves.last()[MuscleGroup.CHEST])
        assertNull(v.baselineUndo.value)
    }

    @Test
    fun `exiting baseline editing clears the undo state`() = runTest(testDispatcher) {
        val v = vm()
        coEvery { targetsRepository.saveTargets(any()) } just Runs

        v.enterBaselinesEditing(listOf(MuscleGroup.CHEST))
        v.setBaseline(MuscleGroup.CHEST, 14)
        v.exitBaselinesEditing()

        assertNull(v.baselineUndo.value)   // død session = død undo
    }
}
