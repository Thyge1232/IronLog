package com.example.mymenuapp.nav

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.formatPeriodizationTag
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.Locale

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IronLogScaffold(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isOnWorkoutGraph = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.WorkoutUnified::class)
    } == true

    val workoutEntry = remember(navBackStackEntry, isOnWorkoutGraph) {
        if (!isOnWorkoutGraph) return@remember null
        runCatching {
            navController.getBackStackEntry<Screen.WorkoutUnified>()
        }.getOrNull()
    }

    val logViewModel: WorkoutSessionViewModel? = workoutEntry?.let {
        hiltViewModel<WorkoutSessionViewModel>(it)
    }

    val onTimerAdd30 = remember(logViewModel) {
        { logViewModel?.timerManager?.addTime(30) ?: Unit }
    }

    val onTimerSkip = remember(logViewModel) {
        { logViewModel?.timerManager?.skipTimer() ?: Unit }
    }
    val onTimerPreset = remember(logViewModel) {
        { seconds: Int -> logViewModel?.startRestTimer(seconds) ?: Unit }
    }
    val onFinishClick = remember(logViewModel) {
        { logViewModel?.openSurvey() ?: Unit }
    }
    val onTodayClick = remember(logViewModel) {
        { logViewModel?.requestScrollToToday() ?: Unit }
    }

    val haptic = LocalHapticFeedback.current


    val logNavFlow = remember(logViewModel) { logViewModel?.isBottomNavVisible ?: flowOf(true) }
    val logNavVisible by logNavFlow.collectAsStateWithLifecycle(initialValue = true)
    val scaffoldState by (logViewModel?.scaffoldUiState ?: flowOf(ScaffoldUiState()))
        .collectAsStateWithLifecycle(initialValue = ScaffoldUiState())
    val isOnBuilderGraph = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.ProgramOverview::class)
    } == true
    val builderEntry = remember(navBackStackEntry, isOnBuilderGraph) {
        if (!isOnBuilderGraph) null
        else runCatching { navController.getBackStackEntry<Screen.ProgramOverview>() }.getOrNull()
    }
    val builderViewModel: ProgramBuilderViewModel? =
        builderEntry?.let { hiltViewModel<ProgramBuilderViewModel>(it) }
    val builderNavHiddenFlow = remember(builderViewModel) {
        builderViewModel?.uiState?.map { it.expandedDayId != null }
            ?: flowOf(false)
    }
    val builderNavHidden by builderNavHiddenFlow.collectAsStateWithLifecycle(initialValue = false)
    val isOnEditExercise = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.EditExercise::class)
    } == true
    val showBottomBar = when {
        isOnEditExercise -> false
        isOnBuilderGraph -> !builderNavHidden
        else -> logNavVisible
    }


    val timerState by (logViewModel?.timerManager?.timerState ?: flowOf(TimerState()))
        .collectAsStateWithLifecycle(initialValue = TimerState())
    val timerBarVisible = logViewModel != null && timerState.isRunning
    LaunchedEffect(logViewModel?.timerManager) {
        logViewModel?.timerManager?.onTimerFinished?.collect {
            haptic.perform(TouchRole.ALERT)
        }
    }

    // LX22: "Finish Workout" existed ONLY as an item in the top bar's overflow menu — measured
    // at (389dp, 58dp) on a 393x873dp screen, which is the far corner from a thumb, reached at
    // the end of a session when the lifter is most tired and most likely holding the phone in
    // one hand. It also shared that menu with "Delete Workout" in red, two rows below it.
    //
    // Same gate as the menu item it duplicates (hasActiveWorkout), so WHEN the app offers to
    // finish is unchanged; only WHERE. The menu item stays: it is the discoverable location for
    // anyone who has learned it, and removing it would be a second change riding on this one.
    val finishBarVisible = logViewModel != null && scaffoldState.hasActiveWorkout
    // P23, the rule for the whole app: a flag that holds a QUESTION or an editor survives
    // (rememberSaveable), a transient popup MENU does not (remember). The manifest sets no
    // screenOrientation and no configChanges, so a rotation recreates the activity — and a
    // half-answered "Delete this workout?" vanishing is a question the user never got to
    // answer, while a dropdown reopening itself under a rotated finger is just noise.
    var showTopBarMenu by remember { mutableStateOf(false) }
    var showEditConfirm by rememberSaveable { mutableStateOf(false) }
    var showDeleteWorkoutConfirm by rememberSaveable { mutableStateOf(false) }
    val restDurationFlow = remember(logViewModel) {
        logViewModel?.uiMetaFlow
            ?.map { it.restTimerDuration }
            ?.distinctUntilChanged()
            ?: flowOf(180)
    }
    val restTimerDuration by restDurationFlow.collectAsStateWithLifecycle(initialValue = 180)

    // P12: both dialogs are the confirm shape and lived in nav/, outside the P4 sweep.
    if (showEditConfirm) {
        IronLogConfirmDialog(
            title = "Edit finished session?",
            body = "You can correct weights, reps and RPE, and un-log or delete sets. Volume and PR history update immediately. Next-session targets are NOT recalculated.",
            confirmLabel = "EDIT",
            // Unlocking a finished session for editing is forward-going, not destructive.
            destructive = false,
            onConfirm = {
                logViewModel?.setEditCompletedSession(true)
                showEditConfirm = false
            },
            onDismiss = { showEditConfirm = false }
        )
    }
    if (showDeleteWorkoutConfirm) {
        IronLogConfirmDialog(
            title = "Delete this workout?",
            body = "This will permanently delete all exercises and logged sets for this date. This action cannot be undone.",
            confirmLabel = "DELETE",
            onConfirm = {
                showDeleteWorkoutConfirm = false
                logViewModel?.let { vm -> vm.deleteWorkout(vm.uiMetaFlow.value.currentPageDate) }
            },
            onDismiss = { showDeleteWorkoutConfirm = false }
        )
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null) {
                val periodization = scaffoldState.activeProgramPeriodization

                val topTitle: String
                val editingTag = if (scaffoldState.isEditingCompletedSession) " · EDITING" else ""
                val blockLine = when {
                    periodization == null -> {
                        topTitle = "WORKOUT"
                        if (scaffoldState.isEditingCompletedSession) "EDITING" else null
                    }
                    else -> {
                        topTitle = periodization.programName
                        formatPeriodizationTag(
                            periodization.blockType.displayName,
                            periodization.weekInBlock
                        ) + editingTag
                    }
                }

                // LX3: the date on its own line, always. Expanding an exercise collapses the
                // muscle strip and the date strip, which left the screen the lifter actually
                // logs in with no date on it at all — and logging into the wrong day is not a
                // mistake the app can undo for them. "TODAY" rather than the date on today,
                // because that is the answer to the question being asked.
                // LX26 (Q1): the day TYPE joins the date on that line, for the same reason and a
                // stronger one. The screen's largest text is the PROGRAM name, which is identical
                // every day and therefore carries nothing about today; what the lifter is training
                // lived only at 8sp inside the strip that this line exists because it disappears.
                //
                // Appended rather than swapped with the title: the owner's day types run 15-16
                // characters ("LOWER 2 - HINGE"), which a top-bar title would truncate, and the
                // program name still says WHICH program is running when several exist.
                // The owner removed the formatted date from this line on 2026-08-13. It was
                // redundant with the date strip immediately below, which shows weekday and number
                // at a larger size.
                //
                // What LX3 above was protecting is NOT gone, but it is weaker, and that is worth
                // knowing before this line is trimmed any further. The strip collapses when an
                // exercise is expanded, so the top bar can be the only thing on screen that says
                // which day is being logged into. The signal that survives is "TODAY": present on
                // today, absent on every other day. Absence is a quieter warning than a date, so
                // if the wrong-day mistake ever actually happens, this is the line to look at
                // first — do not remove the "TODAY" prefix as well.
                val dateLine = scaffoldState.currentPageDate?.let { _ ->
                    val todayPart = "TODAY".takeIf { scaffoldState.currentPageIsToday }
                    val dayTypePart = scaffoldState.currentPageDayType
                        ?.takeIf { type -> type.isNotBlank() }
                        ?.uppercase(Locale.ENGLISH)
                    listOfNotNull(todayPart, dayTypePart)
                        .takeIf { parts -> parts.isNotEmpty() }
                        ?.joinToString(" · ")
                }
                val topSubtitle = listOfNotNull(blockLine, dateLine)
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n")

                CompactIndustrialTopBar(
                    title = topTitle,
                    subtitle = topSubtitle,
                    subtitleColor = TextBlue,   // H2-#4: TextBlueLight #1E40AF ≈7,4:1 på surface (lys),
                    // TextBlueDark #93C5FD i mørk theme – theme-aware token.
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showTopBarMenu = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showTopBarMenu,
                                onDismissRequest = { showTopBarMenu = false }
                            ) {
                                if (scaffoldState.hasActiveWorkout) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Finish Workout",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Done,
                                                null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showTopBarMenu = false
                                            onFinishClick()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Edit Targets") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Tune,
                                            null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showTopBarMenu = false
                                        logViewModel.openTargetEditor()
                                    }
                                )
                                // R4 (audit): recovery-sti = første item på completed sessions.
                                // "Finish Workout" og "Edit Sets" er gensidigt eksklusive
                                // (hasActiveWorkout vs. isCurrentPageCompleted), så rækkefølgen
                                // mellem dem er irrelevant.
                                //
                                // PSM-12: `canEditSets`, ikke `isCurrentPageCompleted` alene.
                                // Gaten er den samme plus `!isSessionFinished` — se
                                // ScaffoldUiState.
                                if (scaffoldState.canEditSets) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (scaffoldState.isEditingCompletedSession) "Done Editing" else "Edit Sets"
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (scaffoldState.isEditingCompletedSession) Icons.Default.Done else Icons.Default.Edit,
                                                null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showTopBarMenu = false
                                            if (scaffoldState.isEditingCompletedSession) {
                                                logViewModel.setEditCompletedSession(false)
                                            } else {
                                                showEditConfirm = true
                                            }
                                        }
                                    )
                                }
                                // `hasActiveWorkout` requires `!isCompleted`, so until 2026-08-13 a
                                // FINISHED session could not be deleted at all — not from this
                                // menu, not from anywhere. A session logged against the wrong date
                                // was therefore permanent, and that is how the owner found this.
                                //
                                // The second half of the gate is `isEditingCompletedSession`, not
                                // `isCurrentPageCompleted`, and the difference is the whole safety
                                // argument: offering it on every completed page would hang an
                                // irreversible red action off every session in the history, one
                                // stray tap from months of work. Behind "Edit Sets" it takes a
                                // deliberate unlock — the confirm dialog for which already says
                                // volume and PR history update immediately — before the delete is
                                // even visible. Two doors, then the delete's own confirm.
                                //
                                // PSM-12 adds a third condition, `!isSessionFinished`: from the
                                // post-session report the first door stood open, because
                                // finishWorkout sets isCompleted and isSessionFinished together.
                                if (scaffoldState.canDeleteWorkout) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Delete Workout",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showTopBarMenu = false
                                            showDeleteWorkoutConfirm = true
                                        }
                                    )
                                }
                                // LX21: "Backup & Restore" stod her, under en divider, som eneste
                                // app-handling i en menu der ellers udelukkende handler om dagens
                                // session — Finish, Edit Targets, Edit Sets, Delete Workout. Den
                                // findes uændret i Settings under "Data", hvor den også bærer
                                // linjen om hvornår der sidst blev taget backup, som denne
                                // genvej ikke gjorde. Divideren forsvinder med den; uden et punkt
                                // under sig adskilte den ingenting.
                            }
                        }
                    }

                )

            }
        },

        bottomBar = {
            Column {
                AnimatedVisibility(visible = timerBarVisible) {
                    RestTimerBar(
                        secondsRemaining = timerState.secondsRemaining,
                        selectedDuration = restTimerDuration,
                        onPresetSelected = onTimerPreset,
                        onSub30 = { logViewModel?.timerManager?.addTime(-30) ?: Unit },
                        onAdd30 = onTimerAdd30,
                        onSkip = onTimerSkip,
                        // The navigation-bar inset belongs to whichever of these bars is LAST,
                        // and the finish bar now sits below this one.
                        applyNavigationPadding = !showBottomBar && !finishBarVisible
                    )
                }
                AnimatedVisibility(visible = finishBarVisible) {
                    FinishWorkoutBar(
                        onFinish = onFinishClick,
                        applyNavigationPadding = !showBottomBar
                    )
                }
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { destination ->
                            // #9 (audit): pushed screens must light their parent tab. Builder belongs to PROGRAMS,
                            // EditExercise to LIBRARY — neither is its own root, so the plain graphClass match
                            // left every tab unselected on those screens.
                            val isSelected = when (destination) {
                                BottomNavDestination.Programs -> currentDestination?.hierarchy?.any {
                                    it.hasRoute(Screen.ProgramList::class) || it.hasRoute(Screen.ProgramOverview::class)
                                } == true
                                BottomNavDestination.Library -> currentDestination?.hierarchy?.any {
                                    it.hasRoute(Screen.ExerciseLibrary::class) || it.hasRoute(Screen.EditExercise::class)
                                } == true
                                // AC3/AC4: Backup and the AI export are listed under Settings,
                                // so Settings is the tab they belong to — same reasoning as
                                // Builder belonging to Programs above. Analytics also offers the
                                // export as a top-bar shortcut; a shortcut does not change where
                                // a screen lives, and lighting Analytics from there would claim
                                // a parent the back stack does not have.
                                BottomNavDestination.Settings -> currentDestination?.hierarchy?.any {
                                    it.hasRoute(Screen.Settings::class) ||
                                            it.hasRoute(Screen.Backup::class) ||
                                            it.hasRoute(Screen.AiExport::class)
                                } == true
                                else -> currentDestination?.hierarchy?.any { it.hasRoute(destination.graphClass) } == true
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.perform(TouchRole.TICK)
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = destination.label,
                                        // P28: 24dp is M3's own NavigationBarItem size and the
                                        // app's standalone-icon size. 22dp appeared exactly
                                        // twice in the codebase and nowhere else.
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DataFontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        // At font scale 1.30 five labels no longer fitted their
                                        // fifth of the bar and wrapped mid-word: "ANALYTIC" over
                                        // a lone "S", "PROGRAM" over another. A nav label is a
                                        // name, not prose — one line, and it shrinks to stay on
                                        // it rather than breaking. The icon above carries the
                                        // meaning if the text ever does run short, and the same
                                        // string is already the item's contentDescription.
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible,
                                        autoSize = TextAutoSize.StepBased(
                                            minFontSize = 8.sp,
                                            maxFontSize = MaterialTheme.typography.labelSmall.fontSize
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = { /* FAB fjernet */ }
    ) { innerPadding ->
        TrainingProgramNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}



/**
 * The session's own way out, in the thumb's half of the screen.
 *
 * Deliberately NOT a solid primary surface. `Log set` in every set row already is one, and the
 * screen's rule is one solid primary at a time — a second would compete with the control the
 * lifter uses forty times a session for the one they use once. An outlined button on the same
 * `surfaceVariant` the rest timer sits on reads as a bar-level action without out-shouting it.
 *
 * It sits BELOW the rest timer on purpose. The timer is transient and demands attention while it
 * runs; the finish action is permanent for the length of the session and should not move when the
 * timer appears and disappears.
 */
@Composable
private fun FinishWorkoutBar(
    onFinish: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        // The border and the label take DIFFERENT blues, and the reason is the threshold each
        // one has to clear. `primary` on `surfaceVariant` measures 4.70:1 light and 4.11:1 dark:
        // fine for the border, which is a non-text boundary at 3:1, and short of the 4.5:1 text
        // floor in dark. It would scrape past on WCAG's large-text exemption — 14sp bold is
        // exactly the 14pt-bold boundary — and that is the exemption this repo has been wrong
        // about before, so it is not being leaned on for the one word that names the action.
        // `TextBlue` is the app's existing blue-text token and measures 7.93:1 / 8.39:1 here.
        OutlinedButton(
            onClick = onFinish,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TextBlue
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                .height(SecondaryActionHeight)
        ) {
            Icon(Icons.Default.Done, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Finish Workout", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RestTimerBar(
    secondsRemaining: Int,
    selectedDuration: Int,
    onPresetSelected: (Int) -> Unit,
    onSub30: () -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val mm = secondsRemaining / 60
    val ss = secondsRemaining % 60
    val timeText = String.format(Locale.US, "%d:%02d", mm, ss)

    // A+B (owner): selectable rest intervals. A preset resets the running timer
    // to that duration AND remembers it as the default for the next logged set.
    // AC3/AC4: the choice now persists via UserPreferencesRepository, and the same value is
    // editable from Settings > Rest timer.
    val presets = remember { listOf(60, 90, 120, 180, 240) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        // LX32: one row, not two. The five preset chips had a full-width row to themselves —
        // a permanent second bar, on the screen where vertical space is scarcest, for a choice
        // that is made rarely and then left alone. Folded into a dropdown anchored on the
        // current value: the bar now states the default AND offers the change in the space one
        // chip used to take.
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
                    .padding(horizontal = ScreenPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = "Rest timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 52.dp)
                )
                Spacer(Modifier.width(8.dp))
                var presetMenuOpen by remember { mutableStateOf(false) }
                Box {
                    TimerPresetChip(
                        label = String.format(Locale.US, "%d:%02d", selectedDuration / 60, selectedDuration % 60),
                        selected = false,
                        trailingCaret = true,
                        onClick = { presetMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false }
                    ) {
                        presets.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = String.format(Locale.US, "%d:%02d", preset / 60, preset % 60),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = DataFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = if (selectedDuration == preset) FontWeight.Bold
                                        else FontWeight.Normal
                                    )
                                },
                                // The current default is ticked rather than merely bolded: the
                                // chip row showed selection by fill, and a menu has no fill.
                                trailingIcon = if (selectedDuration == preset) {
                                    {
                                        Icon(
                                            Icons.Default.Done,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onPresetSelected(preset)
                                    presetMenuOpen = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                CompactTimerButton(
                    label = "−30",
                    onClick = {
                        haptic.perform(TouchRole.TICK); onSub30()
                    }
                )
                CompactTimerButton(
                    label = "+30",
                    onClick = {
                        haptic.perform(TouchRole.TICK); onAdd30()
                    }
                )
                CompactTimerButton(
                    label = "Skip",
                    secondary = true,
                    onClick = {
                        haptic.perform(TouchRole.TICK); onSkip()
                    }
                )
            }

        }
    }
}

@Composable
private fun TimerPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** LX32: marks the chip as a menu anchor rather than one of a row of choices. */
    trailingCaret: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(SecondaryActionHeight)
    ) {
        // LX32-fix: fillMaxHeight + padding, NOT fillMaxSize. Every chip in the old preset row
        // arrived with weight(1f), so it always had a width and fillMaxSize was harmless. As a
        // menu anchor it has no width, and fillMaxSize made it swallow the whole bar — the
        // −30/+30/Skip controls were pushed clean off the screen.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (trailingCaret) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Change rest interval",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTimerButton(
    label: String,
    onClick: () -> Unit,
    secondary: Boolean = false
) {
    // #6 (audit): Skip (secondary) demoted to neutral tonal — it was the darkest
    // element on screen and won the squint-test against the set-log button.
    // primaryContainer stays for ±30s; primary is unique to set-log.
    //
    // Hvorfor tertiaryContainer og ikke secondaryContainer: i DENNE theme er
    // secondaryContainer GraphiteLight (#4B5563), altså netop det mørke element
    // der vandt squint-testen. tertiaryContainer (#E5E7EB lys / #374151 mørk)
    // bærer derfor tonal-rollen — en navngiven theme-undtagelse, ikke en ny hue.
    //
    // UI2-#12: den forklaring stod i en ANDEN, identisk kopi af denne funktion
    // nederst i WorkoutCalendarScreen.kt, som ingen kaldte. Kopien er slettet og
    // begrundelsen flyttet herop, hvor den hører til.
    //
    // Målt efter auditens spørgsmål: mod barens egen surfaceVariant giver
    // tertiaryContainer 1,13:1 (lys) / 1,47:1 (mørk), primaryContainer 1,11:1 /
    // 1,32:1. Skip er altså marginalt den kraftigste af de to fyld — modsat
    // hensigten ovenfor — men forskellen er så lille at den ikke kan ses. Lades
    // stå; noteret så næste læser ikke skal måle det igen.
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (secondary) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.height(48.dp).widthIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = if (secondary) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
