package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * P-13: Rename lever i ⋮-menuen og skriver direkte til repository'et uden at gå
 * gennem ProgramBuilderScreen. Testene her dækker ViewModel-siden af den vej —
 * dialogens state-triade og den defensive navne-guard.
 *
 * CLAUDE.md regel #10: `init{}` collecter `getAllProgramsDaySummary()`. Uden en
 * RIGTIG Flow her (ikke en relaxed mock-Flow) kaster collect'en inde i
 * viewModelScope.launch, og fejlen dukker op som `UncaughtExceptionsBeforeTest`
 * i en HELT ANDEN testfil. Derfor stubbes den i @Before, for alle tests.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingProgramListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val repository = mockk<TrainingProgramRepository>()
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
        viewModel = TrainingProgramListViewModel(repository)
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
}
