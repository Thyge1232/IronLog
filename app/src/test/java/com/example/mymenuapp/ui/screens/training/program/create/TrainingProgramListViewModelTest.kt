package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.StarterProgressionStyle
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Rename-dialog, navne-guard og aktiv-sletning. `getAllProgramsDaySummary` stubbes i @Before: en relaxed Flow kaster i init. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingProgramListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val repository = mockk<TrainingProgramRepository>()
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val clockDate = LocalDate.of(2030, 1, 15)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            clockDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    private lateinit var viewModel: TrainingProgramListViewModel

    private fun summary(
        id: Long,
        name: String,
        isActive: Boolean = false
    ) = ProgramSummary(
        program = ProgramTemplate(id = id, name = name, isActive = isActive),
        dayNames = "Day A",
        daysCount = 1,
        exerciseCount = 3,
        lastTrainedDate = null
    )

    @Before
    fun setUp() {
        every { repository.getAllProgramsDaySummary() } returns flowOf(
            listOf(
                summary(1L, "Full Body 3x"),
                summary(2L, "Upper/Lower Bench", isActive = true)
            )
        )
        coEvery { repository.renameProgram(any(), any()) } just Runs
        coEvery { repository.activateProgram(any()) } just Runs
        coEvery { repository.deleteProgram(any()) } just Runs
        coEvery { programRepository.duplicateProgram(any()) } returns 99L
        viewModel = TrainingProgramListViewModel(repository, programRepository, timeSource)
    }

    @Test
    fun `today comes from the injected clock`() {
        assertEquals(LocalDate.of(2030, 1, 15), viewModel.today)
    }

    @Test
    fun `requesting rename opens the dialog for that program only`() = runTest(testDispatcher) {
        viewModel.onEvent(TrainingProgramListEvent.OnRequestRenameProgram(1L))

        val state = viewModel.uiState.value
        assertEquals(1L, state.showRenameForId)
        // Rename må ikke smitte af på de to andre dialoger — de deler mønster,
        // ikke tilstand.
        assertNull(state.showDeleteConfirmForId)
        assertNull(state.showActivateConfirmForId)
    }

    @Test
    fun `dismissing the rename dialog clears it without touching the repository`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnRequestRenameProgram(1L))
            viewModel.onEvent(TrainingProgramListEvent.OnDismissRenameDialog)

            assertNull(viewModel.uiState.value.showRenameForId)
            coVerify(exactly = 0) { repository.renameProgram(any(), any()) }
        }

    @Test
    fun `the list starts in loading state before the first emission`() {
        val pendingRepository = mockk<TrainingProgramRepository>()
        every { pendingRepository.getAllProgramsDaySummary() } returns emptyFlow()

        val pendingViewModel = TrainingProgramListViewModel(pendingRepository, programRepository, timeSource)

        assertTrue(pendingViewModel.uiState.value.isLoading)
    }

    @Test
    fun `a failing query sets loadError without exposing the raw message`() = runTest(testDispatcher) {
        val failingRepository = mockk<TrainingProgramRepository>()
        every { failingRepository.getAllProgramsDaySummary() } returns flow {
            throw IllegalStateException("SQLITE_ERROR: no such table: program_templates")
        }

        val vm = TrainingProgramListViewModel(failingRepository, programRepository, timeSource)
        advanceUntilIdle()

        // Fejlen er en tilstand med Retry — ikke en tom liste og ikke databasens tekst (R9:LOGIC-018).
        assertTrue(vm.uiState.value.loadError)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.programs.isEmpty())
        assertNull(
            "databasens tekst må ikke sendes til UI'et",
            withTimeoutOrNull(1) { vm.effect.first() }
        )
    }

    @Test
    fun `retrying after a failed load shows the programs`() = runTest(testDispatcher) {
        val retryingRepository = mockk<TrainingProgramRepository>()
        every { retryingRepository.getAllProgramsDaySummary() } returnsMany listOf(
            flow<List<ProgramSummary>> { throw IllegalStateException("boom") },
            flowOf(listOf(summary(1L, "Full Body 3x")))
        )

        val vm = TrainingProgramListViewModel(retryingRepository, programRepository, timeSource)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.loadError)

        vm.onEvent(TrainingProgramListEvent.OnRetryLoad)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.loadError)
        assertEquals(listOf(1L), vm.uiState.value.programs.map { it.program.id })
    }

    @Test
    fun `confirming a new name trims it, persists it and closes the dialog`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnRequestRenameProgram(1L))
            viewModel.onEvent(
                TrainingProgramListEvent.OnConfirmRenameProgram(1L, "  Full Body 4x  ")
            )

            // Trimmet, ikke gemt med brugerens utilsigtede mellemrum.
            coVerify(exactly = 1) { repository.renameProgram(1L, "Full Body 4x") }
            assertNull(viewModel.uiState.value.showRenameForId)
        }

    @Test
    fun `a blank name is rejected in the ViewModel, not only by the disabled button`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnRequestRenameProgram(1L))
            viewModel.onEvent(
                TrainingProgramListEvent.OnConfirmRenameProgram(1L, "   \t  ")
            )

            // Invarianten "et program kan ikke få tomt navn" skal holde uafhængigt
            // af UI'et. Dialogens `enabled = false` er den første spærring, ikke
            // den eneste.
            coVerify(exactly = 0) { repository.renameProgram(any(), any()) }
            assertNull(viewModel.uiState.value.showRenameForId)
        }

    @Test
    fun `an unchanged name after trim skips the write entirely`() = runTest(testDispatcher) {
        viewModel.onEvent(TrainingProgramListEvent.OnRequestRenameProgram(1L))
        viewModel.onEvent(
            TrainingProgramListEvent.OnConfirmRenameProgram(1L, "  Full Body 3x  ")
        )

        // Samme navn som i state efter trim: dialogen lukker, men der bruges ikke
        // en skrivning på ingenting.
        coVerify(exactly = 0) { repository.renameProgram(any(), any()) }
        assertNull(viewModel.uiState.value.showRenameForId)
    }

    @Test
    fun `activating a program flips the flag in state and persists the choice`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnActivateProgram(1L))
            assertEquals(1L, viewModel.uiState.value.showActivateConfirmForId)

            viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(1L))

            val programs = viewModel.uiState.value.programs
            assertTrue(
                "the chosen program becomes active",
                programs.first { it.program.id == 1L }.program.isActive
            )
            assertFalse(
                "only one program is active",
                programs.first { it.program.id == 2L }.program.isActive
            )
            assertNull(viewModel.uiState.value.showActivateConfirmForId)
            coVerify(exactly = 1) { repository.activateProgram(1L) }
        }

    @Test
    fun `activating when no program is active skips the confirm dialog`() =
        runTest(testDispatcher) {
            every { repository.getAllProgramsDaySummary() } returns flowOf(
                listOf(summary(1L, "Full Body 3x"), summary(2L, "Upper/Lower Bench"))
            )
            val vm = TrainingProgramListViewModel(repository, programRepository, timeSource)

            vm.onEvent(TrainingProgramListEvent.OnActivateProgram(1L))

            assertNull(vm.uiState.value.showActivateConfirmForId)
            assertTrue(vm.uiState.value.programs.first { it.program.id == 1L }.program.isActive)
            coVerify(exactly = 1) { repository.activateProgram(1L) }
        }

    @Test
    fun `deleting the active program shows an error and writes nothing`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnRequestDeleteProgram(2L))
            assertEquals(2L, viewModel.uiState.value.showDeleteConfirmForId)

            viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(2L))

            val effect = viewModel.effect.first()
            assertEquals(
                "Cannot delete the active program. Activate another program first.",
                (effect as TrainingProgramListEffect.ShowError).message
            )
            coVerify(exactly = 0) { repository.deleteProgram(any()) }
            assertNull(viewModel.uiState.value.showDeleteConfirmForId)
        }

    @Test
    fun `deleting an inactive program deletes it through the repository`() =
        runTest(testDispatcher) {
            viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(1L))

            coVerify(exactly = 1) { repository.deleteProgram(1L) }
            assertNull(viewModel.uiState.value.showDeleteConfirmForId)
        }

    @Test
    fun `confirming delete clears showDeleteConfirmForId synchronously before delete finishes`() =
        runTest(testDispatcher) {
            val gate = CompletableDeferred<Unit>()
            coEvery { repository.deleteProgram(1L) } coAnswers { gate.await() }

            viewModel.onEvent(TrainingProgramListEvent.OnRequestDeleteProgram(1L))
            assertEquals(1L, viewModel.uiState.value.showDeleteConfirmForId)

            viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(1L))
            assertNull(viewModel.uiState.value.showDeleteConfirmForId)

            gate.complete(Unit)
            advanceUntilIdle()
            coVerify(exactly = 1) { repository.deleteProgram(1L) }
        }

    @Test
    fun `failed activation rollback restores only isActive without discarding concurrent updates`() =
        runTest(testDispatcher) {
            val programsFlow = MutableStateFlow(
                listOf(
                    summary(id = 1L, name = "Upper/Lower", isActive = false),
                    summary(id = 2L, name = "PPL", isActive = true)
                )
            )
            val gate = CompletableDeferred<Unit>()
            every { repository.getAllProgramsDaySummary() } returns programsFlow
            coEvery { repository.activateProgram(1L) } coAnswers {
                gate.await()
                throw RuntimeException("disk error")
            }

            val vm = TrainingProgramListViewModel(repository, programRepository, timeSource)
            vm.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(1L))

            // Concurrent list update arrives while activateProgram is suspended
            programsFlow.value = listOf(
                summary(id = 1L, name = "Upper/Lower Renamed", isActive = true),
                summary(id = 2L, name = "PPL", isActive = false)
            )

            gate.complete(Unit)
            advanceUntilIdle()

            val byId = vm.uiState.value.programs.associateBy { it.program.id }
            assertEquals("Upper/Lower Renamed", byId.getValue(1L).program.name)
            assertFalse(byId.getValue(1L).program.isActive)
            assertTrue(byId.getValue(2L).program.isActive)
        }

    @Test
    fun `duplicating a program calls ProgramRepository and reports success`() = runTest(testDispatcher) {
        viewModel.onEvent(TrainingProgramListEvent.OnDuplicateProgram(1L))
        advanceUntilIdle()

        coVerify(exactly = 1) { programRepository.duplicateProgram(1L) }
        val effect = viewModel.effect.first()
        assertEquals("Program duplicated", (effect as TrainingProgramListEffect.ShowMessage).message)
    }

    @Test
    fun `duplicating a missing program emits an error`() = runTest(testDispatcher) {
        coEvery { programRepository.duplicateProgram(1L) } returns null

        viewModel.onEvent(TrainingProgramListEvent.OnDuplicateProgram(1L))
        advanceUntilIdle()

        val effect = viewModel.effect.first()
        assertEquals(
            "Failed to duplicate program. Check storage.",
            (effect as TrainingProgramListEffect.ShowError).message
        )
    }

    @Test
    fun `creating from starter split in empty list activates it and navigates to builder`() =
        runTest(testDispatcher) {
            every { repository.getAllProgramsDaySummary() } returns flowOf(emptyList())
            coEvery {
                programRepository.createProgramFromStarterSplit(
                    splitId = StarterSplitId.UPPER_LOWER_4D,
                    activate = true
                )
            } returns 55L
            val vm = TrainingProgramListViewModel(repository, programRepository, timeSource)

            vm.onEvent(TrainingProgramListEvent.OnCreateFromStarterSplit(StarterSplitId.UPPER_LOWER_4D))
            advanceUntilIdle()

            coVerify(exactly = 1) {
                programRepository.createProgramFromStarterSplit(
                    splitId = StarterSplitId.UPPER_LOWER_4D,
                    activate = true
                )
            }
            val effect = vm.effect.first()
            assertEquals(55L, (effect as TrainingProgramListEffect.NavigateToEdit).programId)
            assertFalse(vm.uiState.value.isCreatingStarter)
        }

    @Test
    fun `starter split creation failure emits error and resets loading flag`() =
        runTest(testDispatcher) {
            every { repository.getAllProgramsDaySummary() } returns flowOf(emptyList())
            coEvery {
                programRepository.createProgramFromStarterSplit(any(), any(), any(), any())
            } throws RuntimeException("disk full")
            val vm = TrainingProgramListViewModel(repository, programRepository, timeSource)

            vm.onEvent(TrainingProgramListEvent.OnCreateFromStarterSplit(StarterSplitId.FULL_BODY_3D))
            advanceUntilIdle()

            val effect = vm.effect.first()
            assertEquals(
                "Failed to create starter program. Check storage.",
                (effect as TrainingProgramListEffect.ShowError).message
            )
            assertFalse(vm.uiState.value.isCreatingStarter)
        }

    @Test
    fun `creating from starter split with activateAndGoToToday emits NavigateToToday`() =
        runTest(testDispatcher) {
            every { repository.getAllProgramsDaySummary() } returns flowOf(listOf(summary(id = 1L, name = "Old", isActive = true)))
            coEvery {
                programRepository.createProgramFromStarterSplit(
                    splitId = StarterSplitId.FULL_BODY_3D,
                    activate = true
                )
            } returns 77L
            coEvery { programRepository.getProgramById(77L) } returns null
            val vm = TrainingProgramListViewModel(repository, programRepository, timeSource)

            vm.onEvent(
                TrainingProgramListEvent.OnCreateFromStarterSplit(
                    splitId = StarterSplitId.FULL_BODY_3D,
                    progressionStyle = StarterProgressionStyle.DOUBLE_PROGRESSION,
                    activateAndGoToToday = true
                )
            )
            advanceUntilIdle()

            coVerify(exactly = 1) {
                programRepository.createProgramFromStarterSplit(
                    splitId = StarterSplitId.FULL_BODY_3D,
                    activate = true
                )
            }
            val effect = vm.effect.first()
            assertEquals(TrainingProgramListEffect.NavigateToToday, effect)
            assertFalse(vm.uiState.value.isCreatingStarter)
        }
}
