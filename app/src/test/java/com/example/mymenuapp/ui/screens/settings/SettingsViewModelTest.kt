package com.example.mymenuapp.ui.screens.settings

import com.example.mymenuapp.data.health.HealthConnectAvailability
import com.example.mymenuapp.data.health.HealthConnectSyncManager
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

// Binder prefs × lastBackupAt og skriveveje (regel 5: én delt dispatcher;
// regel 10: begge flows stubbes ved konstruktion, så ingen init-kollektør slipper løs).
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    /** De tre felter uden default — resten har data-klassens egne. */
    private fun prefs() = UserPreferences(
        startDate = null,
        nextWorkoutIndex = 0,
        hasSeenAiDisclaimer = false
    )

    private fun repository(
        prefs: UserPreferences,
        backupAt: Long?,
        askedNotificationPermission: Boolean = false
    ): UserPreferencesRepository {
        val repo = mockk<UserPreferencesRepository>(relaxed = true)
        every { repo.userPreferencesFlow } returns flowOf(prefs)
        every { repo.lastBackupAt } returns flowOf(backupAt)
        every { repo.askedNotificationPermission } returns flowOf(askedNotificationPermission)
        return repo
    }

    private fun defaultHealthConnectManager(): HealthConnectSyncManager =
        mockk<HealthConnectSyncManager>(relaxed = true).apply {
            every { checkAvailability() } returns HealthConnectAvailability.AVAILABLE_FRAMEWORK
        }

    private fun createViewModel(
        repo: UserPreferencesRepository,
        hcManager: HealthConnectSyncManager = defaultHealthConnectManager()
    ): SettingsViewModel = SettingsViewModel(
        userPrefsRepository = repo,
        ioDispatcher = testDispatcher,
        healthConnectSyncManager = hcManager
    )

    @Test
    fun `uiState reflects preferences and the last backup time`() = runTest(testDispatcher) {
        val repo = repository(
            prefs = UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                isTimerSoundEnabled = false,
                isTimerBeepEnabled = true,
                restTimerSeconds = 90,
                themeMode = ThemeMode.DARK,
                lastBackupAt = 1_700_000_000_000L,
                isTimerVibrateEnabled = false,
                keepScreenAwakeDuringWorkout = true,
                plate25KgEnabled = true,
                plate125KgEnabled = false,
                postPeakStraightSetsDropPct = 15
            ),
            backupAt = 1_700_000_000_000L,
            askedNotificationPermission = true
        )
        val vm = createViewModel(repo)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(90, vm.uiState.value.restTimerSeconds)
        assertEquals(false, vm.uiState.value.isTimerSoundEnabled)
        assertEquals(true, vm.uiState.value.isTimerBeepEnabled)
        assertEquals(false, vm.uiState.value.isTimerVibrateEnabled)
        assertEquals(true, vm.uiState.value.keepScreenAwakeDuringWorkout)
        assertEquals(true, vm.uiState.value.plate25KgEnabled)
        assertEquals(false, vm.uiState.value.plate125KgEnabled)
        assertEquals(15, vm.uiState.value.postPeakStraightSetsDropPct)
        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
        assertEquals(1_700_000_000_000L, vm.uiState.value.lastBackupAt)
        assertEquals(true, vm.uiState.value.askedNotificationPermission)
    }

    @Test
    fun `uiState keeps null backup time when no backup exists`() = runTest(testDispatcher) {
        val vm = createViewModel(repository(prefs(), null))
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertNull(vm.uiState.value.lastBackupAt)
    }

    @Test
    fun `setRestTimerSeconds delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setRestTimerSeconds(120)
        coVerify { repo.setRestTimerSeconds(120) }
    }

    @Test
    fun `setThemeMode delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setThemeMode(ThemeMode.LIGHT)
        coVerify { repo.setThemeMode(ThemeMode.LIGHT) }
    }

    @Test
    fun `setTimerSoundEnabled delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setTimerSoundEnabled(false)
        coVerify { repo.setTimerSoundEnabled(false) }
    }

    @Test
    fun `setTimerBeepEnabled delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setTimerBeepEnabled(true)
        coVerify { repo.setTimerBeepEnabled(true) }
    }

    @Test
    fun `setTimerVibrateEnabled delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setTimerVibrateEnabled(false)
        coVerify { repo.setTimerVibrateEnabled(false) }
    }

    @Test
    fun `setKeepScreenAwakeDuringWorkout delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)
        vm.setKeepScreenAwakeDuringWorkout(true)
        coVerify { repo.setKeepScreenAwakeDuringWorkout(true) }
    }

    @Test
    fun `plate toggles delegate to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)

        vm.setPlate25KgEnabled(true)
        vm.setPlate125KgEnabled(false)

        coVerify { repo.setPlate25KgEnabled(true) }
        coVerify { repo.setPlate125KgEnabled(false) }
    }

    @Test
    fun `setPostPeakStraightSetsDropPct delegates to the repository`() = runTest(testDispatcher) {
        val repo = repository(prefs(), null)
        val vm = createViewModel(repo)

        vm.setPostPeakStraightSetsDropPct(5)

        coVerify { repo.setPostPeakStraightSetsDropPct(5) }
    }

    @Test
    fun `updateTimerNotificationsEnabled updates uiState and markNotificationPermissionAsked persists`() =
        runTest(testDispatcher) {
            val repo = repository(prefs(), null)
            val vm = createViewModel(repo)
            backgroundScope.launch { vm.uiState.collect {} }
            advanceUntilIdle()

            assertEquals(true, vm.uiState.value.areTimerNotificationsEnabled)
            vm.updateTimerNotificationsEnabled(false)
            assertEquals(false, vm.uiState.value.areTimerNotificationsEnabled)

            vm.markNotificationPermissionAsked()
            coVerify { repo.setAskedNotificationPermission(true) }
        }

    @Test
    fun `uiState reflects HealthConnectSyncManager availability and refresh updates it`() =
        runTest(testDispatcher) {
            val repo = repository(prefs(), null)
            val hcManager = mockk<HealthConnectSyncManager>()
            every { hcManager.checkAvailability() } returnsMany listOf(
                HealthConnectAvailability.UNAVAILABLE,
                HealthConnectAvailability.AVAILABLE_FRAMEWORK
            )
            val vm = createViewModel(repo, hcManager)
            backgroundScope.launch { vm.uiState.collect {} }
            advanceUntilIdle()

            assertEquals(HealthConnectAvailability.UNAVAILABLE, vm.uiState.value.healthConnectAvailability)

            vm.refreshHealthConnectAvailability()
            advanceUntilIdle()

            assertEquals(HealthConnectAvailability.AVAILABLE_FRAMEWORK, vm.uiState.value.healthConnectAvailability)
        }
}
