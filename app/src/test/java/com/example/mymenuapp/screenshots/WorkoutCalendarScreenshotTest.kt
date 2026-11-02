package com.example.mymenuapp.screenshots

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.log.MuscleVolume
import com.example.mymenuapp.ui.screens.training.log.PAGER_CENTER
import com.example.mymenuapp.ui.screens.training.log.PAGER_PAGE_COUNT
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarContent
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.testExercise
import com.example.mymenuapp.ui.screens.training.log.testPage
import com.example.mymenuapp.ui.screens.training.log.testSet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// Dato og side er fastlåst (`testPage`); ingen hiltViewModel, så regel 27's midnatsloop konstrueres aldrig.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate = LocalDate.of(2026, 8, 27)

    private val pageCache = mapOf(fixedDate to testPage(fixedDate))

    private val rotationMuscles = persistentListOf(
        MuscleVolume(muscleGroup = MuscleGroup.CHEST, hardSetsDone = 2, weeklyTarget = 8),
        MuscleVolume(muscleGroup = MuscleGroup.TRICEPS, hardSetsDone = 4, weeklyTarget = 4)
    )

    private fun capture(
        name: String,
        dark: Boolean,
        dayOffset: Int = 0,
        cache: Map<LocalDate, WorkoutPageState> = pageCache,
        labels: Map<LocalDate, DayLabel> = emptyMap(),
        volumes: ImmutableList<MuscleVolume> = rotationMuscles,
        hideChrome: Boolean = false,
        hasProgram: Boolean = true,
        nextUpDayName: String? = null,
        weekAdvanceLabel: String? = null
    ) {
        compose.setContent {
            val today = fixedDate
            val pagerState = rememberPagerState(initialPage = PAGER_CENTER + dayOffset) {
                PAGER_PAGE_COUNT
            }
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply {
                    if (hideChrome) {
                        cache[fixedDate]?.exercises?.forEach { put(it.clientId, true) }
                    }
                }
            }

            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarContent(
                        today = today,
                        pagerState = pagerState,
                        pageToDate = { page -> today.plusDays((page - PAGER_CENTER).toLong()) },
                        dayLabels = labels,
                        pageCache = cache,
                        rotationDays = 8,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        expandedStates = expandedStates,
                        isEditingCompletedSession = false,
                        uiCurrentPageDate = today,
                        onDateSelected = {},
                        onSelectedDateTapped = {},
                        onBuildScratch = {},
                        onImportFromProgram = {},
                        onCopyFromHistory = {},
                        onGoToToday = {},
                        onCellTap = { _, _, _, _ -> },
                        onEmptyAction = {},
                        onLogSet = { _, _, _ -> },
                        onUpdateSet = { _, _, _, _, _ -> },
                        onSwap = { _, _ -> },
                        onAddSet = { _, _ -> },
                        onDeleteSet = { _, _ -> },
                        onDeleteExercise = { _, _ -> },
                        onSaveNotes = { _, _, _ -> },
                        onReorder = { _, _ -> },
                        onAddExercise = {},
                        onFetchHistoryNotes = { _, _ -> emptyList() },
                        onSetExerciseRestSeconds = { _, _ -> },
                        muscleVolumes = volumes,
                        hideDateChrome = hideChrome,
                        hasProgram = hasProgram,
                        nextUpDayName = nextUpDayName,
                        weekAdvanceLabel = weekAdvanceLabel
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `workout calendar light`() = capture("workout-calendar-light", dark = false)

    @Test
    fun `workout calendar dark`() = capture("workout-calendar-dark", dark = true)

    @Test
    fun `workout calendar empty past light`() = capture(
        "workout-calendar-empty-past-light",
        dark = false,
        dayOffset = -2,
        cache = mapOf(
            fixedDate.minusDays(2) to WorkoutPageState.empty(fixedDate.minusDays(2))
        ),
        labels = mapOf(fixedDate.minusDays(2) to DayLabel(dayType = "Legs A", isCompleted = false)),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar empty past dark`() = capture(
        "workout-calendar-empty-past-dark",
        dark = true,
        dayOffset = -2,
        cache = mapOf(
            fixedDate.minusDays(2) to WorkoutPageState.empty(fixedDate.minusDays(2))
        ),
        labels = mapOf(fixedDate.minusDays(2) to DayLabel(dayType = "Legs A", isCompleted = false)),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar empty future light`() = capture(
        "workout-calendar-empty-future-light",
        dark = false,
        dayOffset = 2,
        cache = mapOf(
            fixedDate.plusDays(2) to WorkoutPageState.empty(fixedDate.plusDays(2))
        ),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar empty future dark`() = capture(
        "workout-calendar-empty-future-dark",
        dark = true,
        dayOffset = 2,
        cache = mapOf(
            fixedDate.plusDays(2) to WorkoutPageState.empty(fixedDate.plusDays(2))
        ),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar loading light`() = capture(
        "workout-calendar-loading-light",
        dark = false,
        dayOffset = 2,
        cache = emptyMap(),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar loading dark`() = capture(
        "workout-calendar-loading-dark",
        dark = true,
        dayOffset = 2,
        cache = emptyMap(),
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar expanded light`() = capture(
        "workout-calendar-expanded-light",
        dark = false,
        hideChrome = true
    )

    @Test
    fun `workout calendar expanded dark`() = capture(
        "workout-calendar-expanded-dark",
        dark = true,
        hideChrome = true
    )

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout calendar large font light`() =
        capture("workout-calendar-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout calendar large font dark`() =
        capture("workout-calendar-large-font-dark", dark = true)

    private val noProgramToday = mapOf(fixedDate to WorkoutPageState.empty(fixedDate))

    @Test
    fun `workout calendar no program light`() = capture(
        "workout-calendar-no-program-light", dark = false,
        cache = noProgramToday, volumes = persistentListOf(), hasProgram = false
    )

    @Test
    fun `workout calendar no program dark`() = capture(
        "workout-calendar-no-program-dark", dark = true,
        cache = noProgramToday, volumes = persistentListOf(), hasProgram = false
    )

    @Test
    fun `workout calendar next up light`() = capture(
        "workout-calendar-next-up-light", dark = false,
        cache = noProgramToday, nextUpDayName = "Pull A",
        volumes = persistentListOf()
    )

    @Test
    fun `workout calendar next up dark`() = capture(
        "workout-calendar-next-up-dark", dark = true,
        cache = noProgramToday, nextUpDayName = "Pull A",
        volumes = persistentListOf()
    )

    private val partialYesterday = fixedDate.minusDays(1)
    private val partialCache = mapOf(
        partialYesterday to testPage(
            partialYesterday,
            exercises = listOf(testExercise(sets = listOf(testSet(id = 1L, isCompleted = true))))
        )
    )
    private val partialLabels = mapOf(partialYesterday to DayLabel("Push", isCompleted = false))

    @Test
    fun `workout calendar partial day light`() = capture(
        "workout-calendar-partial-light", dark = false, dayOffset = -1,
        cache = partialCache, labels = partialLabels, volumes = persistentListOf()
    )

    @Test
    fun `workout calendar partial day dark`() = capture(
        "workout-calendar-partial-dark", dark = true, dayOffset = -1,
        cache = partialCache, labels = partialLabels, volumes = persistentListOf()
    )

    // UX-001: påmindelsen på Today, mens ugen ikke er rykket frem.
    @Test
    fun `workout calendar week complete light`() = capture(
        "workout-calendar-week-complete-light", dark = false,
        weekAdvanceLabel = "Advance to Peak week 1"
    )

    @Test
    fun `workout calendar week complete dark`() = capture(
        "workout-calendar-week-complete-dark", dark = true,
        weekAdvanceLabel = "Advance to Peak week 1"
    )
}
