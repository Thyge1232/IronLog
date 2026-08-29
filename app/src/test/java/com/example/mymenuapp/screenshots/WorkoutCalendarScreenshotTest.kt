package com.example.mymenuapp.screenshots

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.training.log.PAGER_CENTER
import com.example.mymenuapp.ui.screens.training.log.PAGER_PAGE_COUNT
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarContent
import com.example.mymenuapp.ui.screens.training.log.testPage
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Screenshot tests for the LOG calendar: the date strip plus the swipeable per-day page holder.
 *
 * `WorkoutSessionScreen` already has goldens for the active session; this covers the calendar
 * container around it. The date is pinned so the golden does not move with the run day, and the
 * page is fixed through `testPage` — no `hiltViewModel`, no coroutines, so rule 27's midnight loop
 * in `WorkoutSessionViewModel` is never constructed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate = LocalDate.of(2026, 8, 27)

    private val pageCache = mapOf(fixedDate to testPage(fixedDate))

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            val today = fixedDate
            val pagerState = rememberPagerState(initialPage = PAGER_CENTER) { PAGER_PAGE_COUNT }
            val expandedStates = remember { mutableStateMapOf<String, Boolean>() }

            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarContent(
                        today = today,
                        pagerState = pagerState,
                        pageToDate = { page -> today.plusDays((page - PAGER_CENTER).toLong()) },
                        completedDayTypes = emptyMap(),
                        pageCache = pageCache,
                        programName = null,
                        nextDayTemplateId = null,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        expandedStates = expandedStates,
                        stripsVisible = true,
                        isEditingCompletedSession = false,
                        uiCurrentPageDate = today,
                        onDateSelected = {},
                        onSelectedDateTapped = {},
                        onCreateFromTemplate = { _, _ -> },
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
                        onFetchHistoryNotes = { _, _ -> emptyList() }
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
}
