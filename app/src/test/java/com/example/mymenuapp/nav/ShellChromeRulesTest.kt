package com.example.mymenuapp.nav

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** UX-003, UX-004, UX-005, UX-006, UX-011, UI-002: skallens regler uden rendering. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShellChromeRulesTest {

    @Test
    fun `bundnav skjules i ovelsesvalget fra builderen`() {
        assertFalse(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isOnBuilderGraph = true,
                builderNavHidden = false,
                isExerciseCardExpanded = false,
                isExerciseSelection = true
            )
        )
        assertTrue(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isOnBuilderGraph = true,
                builderNavHidden = false,
                isExerciseCardExpanded = false,
                isExerciseSelection = false
            )
        )
    }

    @Test
    fun `bundnav og topbar skjules naar sessionen er afsluttet`() {
        assertFalse(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isOnBuilderGraph = false,
                builderNavHidden = false,
                isExerciseCardExpanded = false,
                isSessionFinished = true
            )
        )
        assertFalse(appChromeVisible(isSessionFinished = true))
        assertTrue(appChromeVisible(isSessionFinished = false))
    }

    @Test
    fun `hvilebaren bliver staaende efter nul og skjules efter tre minutter`() {
        assertEquals(
            RestBarMode.Running,
            restBarMode(
                isRunning = true,
                doneSecondsAgo = null,
                numpadOpen = false,
                sessionFinished = false,
                allSetsLogged = false
            )
        )
        assertEquals(
            RestBarMode.Finished(23),
            restBarMode(
                isRunning = false,
                doneSecondsAgo = 23,
                numpadOpen = false,
                sessionFinished = false,
                allSetsLogged = false
            )
        )
        assertEquals(
            RestBarMode.Hidden,
            restBarMode(
                isRunning = false,
                doneSecondsAgo = RestDoneWindowSeconds + 1,
                numpadOpen = false,
                sessionFinished = false,
                allSetsLogged = false
            )
        )
        assertEquals(
            RestBarMode.Hidden,
            restBarMode(
                isRunning = false,
                doneSecondsAgo = 10,
                numpadOpen = true,
                sessionFinished = false,
                allSetsLogged = false
            )
        )
        assertEquals(
            RestBarMode.Hidden,
            restBarMode(
                isRunning = false,
                doneSecondsAgo = 10,
                numpadOpen = false,
                sessionFinished = true,
                allSetsLogged = false
            )
        )
    }

    @Test
    fun `efter sidste saet giver pladsen til afslut-baren`() {
        assertEquals(
            RestBarMode.Hidden,
            restBarMode(
                isRunning = false,
                doneSecondsAgo = 5,
                numpadOpen = false,
                sessionFinished = false,
                allSetsLogged = true
            )
        )
    }

    @Test
    fun `optaellingen ryddes af naeste saet eller en ny hvile`() {
        assertTrue(restDoneClearedBy(isRunning = true, loggedSetCount = 3, loggedSetsWhenDone = 3))
        assertTrue(restDoneClearedBy(isRunning = false, loggedSetCount = 4, loggedSetsWhenDone = 3))
        assertFalse(restDoneClearedBy(isRunning = false, loggedSetCount = 3, loggedSetsWhenDone = 3))
    }

    @Test
    fun `hvile-optaelling overlever rotation via gemt starttidspunkt`() {
        assertNull(restDoneElapsedSeconds(startElapsedMs = null, nowElapsedMs = 50_000L))
        assertEquals(15, restDoneElapsedSeconds(startElapsedMs = 10_000L, nowElapsedMs = 25_000L))
        assertNull(restDoneElapsedSeconds(startElapsedMs = 10_000L, nowElapsedMs = 10_000L + RestDoneWindowSeconds * 1000L))
        assertNull(restDoneElapsedSeconds(startElapsedMs = 50_000L, nowElapsedMs = 10_000L))
    }

    @Test
    fun `den faste bundplads viser hvilebaren over afslut-baren`() {
        assertEquals(
            WorkoutBottomSlotContent.RestTimer,
            workoutBottomSlotContent(RestBarMode.Finished(5), finishVisible = true)
        )
        assertEquals(
            WorkoutBottomSlotContent.Finish,
            workoutBottomSlotContent(RestBarMode.Hidden, finishVisible = true)
        )
        assertEquals(
            WorkoutBottomSlotContent.None,
            workoutBottomSlotContent(RestBarMode.Hidden, finishVisible = false)
        )
    }

    @Test
    fun `bundslotten er lige saa hoej som hvilebaren`() {
        assertEquals(80.dp, WorkoutBottomSlotHeight)
    }

    @Test
    fun `fardig-barens optaelling har fast format`() {
        assertEquals("+0:23", formatRestDone(23))
        assertEquals("+1:05", formatRestDone(65))
    }

    @Test
    fun `afslut-baren er tonal indtil alle saet er logget`() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            assertEquals(
                scheme.secondaryContainer to scheme.onSecondaryContainer,
                finishBarColors(allSetsLogged = false, scheme = scheme)
            )
            assertEquals(
                scheme.primary to scheme.onPrimary,
                finishBarColors(allSetsLogged = true, scheme = scheme)
            )
        }
    }

    @Test
    fun `fanelabels faar en faelles stoerrelse der passer den bredeste`() {
        val labels = listOf("Today", "Program", "Exercises", "Progress")
        // Bredden vokser lineært med tekstlængden, så testen ikke afhænger af en font.
        val measure: (String, TextUnit) -> Float = { text, size -> text.length * size.value * 8f }

        assertEquals(
            12.sp,
            sharedNavLabelFontSize(labels, 12.sp, 4.sp, budgetPx = 9 * 12 * 8f, measureWidthPx = measure)
        )
        val fitted = sharedNavLabelFontSize(labels, 12.sp, 4.sp, budgetPx = 700f, measureWidthPx = measure)
        assertTrue(fitted.value < 12f)
        assertTrue(labels.all { measure(it, fitted) <= 700f })
        assertEquals(
            4.sp,
            sharedNavLabelFontSize(labels, 12.sp, 4.sp, budgetPx = 10f, measureWidthPx = measure)
        )
    }

    @Test
    fun `today-hovedet hedder fanen og viser program og blok`() {
        val header = logTopBarHeader(
            isToday = true,
            periodization = periodization(),
            date = LocalDate.of(2026, 10, 28),
            dayType = "Push A",
            isEditingCompletedSession = false
        )
        assertEquals("Today", header.title)
        assertEquals("Upper Lower · Accumulation · Wk 3", header.subtitle)
        assertEquals(
            bottomNavItems.first { it.route == Screen.WorkoutUnified }.label,
            LogTopBarTitle
        )
    }

    @Test
    fun `et pas fra en anden dag viser datoen i stedet for blok og uge`() {
        val header = logTopBarHeader(
            isToday = false,
            periodization = periodization(),
            date = LocalDate.of(2026, 10, 21),
            dayType = "Push A",
            isEditingCompletedSession = false
        )
        assertEquals("Today", header.title)
        assertEquals("Wed 21 Oct · Push A", header.subtitle)
    }

    @Test
    fun `redigering af et afsluttet pas markeres i undertitlen`() {
        val header = logTopBarHeader(
            isToday = false,
            periodization = periodization(),
            date = LocalDate.of(2026, 10, 21),
            dayType = "Push A",
            isEditingCompletedSession = true
        )
        assertEquals("Wed 21 Oct · Push A · Editing", header.subtitle)
    }

    @Test
    fun `uden program og dag staar titlen alene`() {
        val header = logTopBarHeader(
            isToday = true,
            periodization = null,
            date = null,
            dayType = null,
            isEditingCompletedSession = false
        )
        assertEquals("Today", header.title)
        assertNull(header.subtitle)
    }

    @Test
    fun `timeraflaesningen er onSurface i begge temaer`() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            assertEquals(scheme.onSurface, timerReadoutColor(scheme))
        }
    }

    @Test
    fun `redigeringsdialogen lover ikke laengere uaendrede maalsaetninger`() {
        assertEquals("Edit finished session?", EditFinishedSessionTitle)
        assertFalse(EditFinishedSessionBody.contains("not recalculated"))
        assertTrue(EditFinishedSessionBody.contains("update when you finish editing"))
    }

    @Test
    fun `topmenuen tilbyder discard paa en ufaerdig dag`() {
        assertEquals(
            "Discard workout",
            workoutDestructiveAction(ScaffoldUiState(hasActiveWorkout = true))?.menuLabel
        )
        assertEquals(
            "Delete workout",
            workoutDestructiveAction(ScaffoldUiState(isEditingCompletedSession = true))?.menuLabel
        )
        assertNull(workoutDestructiveAction(ScaffoldUiState()))
        assertNull(
            workoutDestructiveAction(
                ScaffoldUiState(hasActiveWorkout = true, isSessionFinished = true)
            )
        )
    }

    @Test
    fun `live pas-status formateres med tid og saettaeller`() {
        assertNull(formatLiveSessionStatus(loggedSets = 0, totalSets = 0, elapsedMinutes = 10))
        assertEquals("0/14 sets", formatLiveSessionStatus(loggedSets = 0, totalSets = 14, elapsedMinutes = null))
        assertEquals("42 min · 9/14 sets", formatLiveSessionStatus(loggedSets = 9, totalSets = 14, elapsedMinutes = 42))
    }

    private fun periodization() = ProgramPeriodization(
        programId = 1L,
        programName = "Upper Lower",
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 3,
        currentWeek = 3,
        progressionScheme = "rpe"
    )
}
