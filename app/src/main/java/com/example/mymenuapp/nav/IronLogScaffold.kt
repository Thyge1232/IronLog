package com.example.mymenuapp.nav

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import android.annotation.SuppressLint
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.HazeState
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.SettingsTopBarAction
import com.example.mymenuapp.ui.components.formatPeriodizationTag
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.NavLabelMinFontSize
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.navigationBlue
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.reflect.KClass

private val DELETE_DIALOG_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val EMPTY_SCAFFOLD_STATE_FLOW = flowOf(ScaffoldUiState())
private val EMPTY_LIVE_STATUS_FLOW = flowOf<LiveSessionStatus?>(null)
private val FALSE_FLOW = flowOf(false)

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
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

    val scaffoldTimerViewModel: ScaffoldTimerViewModel = hiltViewModel()
    val timerManager = scaffoldTimerViewModel.timerManager
    val onTimerAdd30 = remember(timerManager) { { timerManager.addTime(30) } }
    val onTimerSkip = remember(scaffoldTimerViewModel) { { scaffoldTimerViewModel.skipTimer() } }
    val onTimerPreset = remember(logViewModel, scaffoldTimerViewModel) {
        { seconds: Int ->
            if (logViewModel != null) logViewModel.startRestTimer(seconds)
            else scaffoldTimerViewModel.selectRestPreset(seconds)
        }
    }
    val onFinishClick = remember(logViewModel) {
        { logViewModel?.openSurvey() ?: Unit }
    }

    val haptic = LocalHapticFeedback.current

    val scaffoldStateFlow = remember(logViewModel) {
        logViewModel?.scaffoldUiState ?: EMPTY_SCAFFOLD_STATE_FLOW
    }
    val scaffoldState by scaffoldStateFlow.collectAsStateWithLifecycle(initialValue = ScaffoldUiState())
    val liveStatusFlow = remember(logViewModel) {
        logViewModel?.state?.map { s ->
            val page = s.pageCache[s.currentPageDate]
            val workout = page?.workout
            val exercises = page?.exercises
            if (workout == null || workout.isCompleted || exercises.isNullOrEmpty() || s.isSessionFinished) {
                null
            } else {
                var logged = 0
                var total = 0
                for (ex in exercises) {
                    for (set in ex.sets) {
                        total++
                        if (set.isCompleted) logged++
                    }
                }
                if (total <= 0) null else LiveSessionStatus(logged, total, s.sessionStartTime)
            }
        }?.distinctUntilChanged() ?: EMPTY_LIVE_STATUS_FLOW
    }
    val liveSessionStatus by liveStatusFlow.collectAsStateWithLifecycle(initialValue = null)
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
        builderViewModel?.uiState?.map { it.expandedDayId != null }?.distinctUntilChanged()
            ?: FALSE_FLOW
    }
    val builderNavHidden by builderNavHiddenFlow.collectAsStateWithLifecycle(initialValue = false)
    val isOnEditExercise = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.EditExercise::class)
    } == true
    val isOnStandaloneScreen = currentDestination?.hierarchy?.any { destination ->
        bottomNavHiddenScreens.any { destination.hasRoute(it) }
    } == true
    // UX-005: builderens "tilføj øvelse" er et fokusflow (DESIGN.md regel 10) — bundnav skjules.
    val isExerciseSelection = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.ExerciseLibrary::class)
    } == true && runCatching {
        navBackStackEntry?.toRoute<Screen.ExerciseLibrary>()?.isSelectionMode
    }.getOrNull() == true
    val showBottomBar = bottomNavVisible(
        isOnStandaloneScreen = isOnStandaloneScreen,
        isOnEditExercise = isOnEditExercise,
        isOnBuilderGraph = isOnBuilderGraph,
        builderNavHidden = builderNavHidden,
        isExerciseCardExpanded = scaffoldState.isExerciseCardExpanded,
        isExerciseSelection = isExerciseSelection,
        isSessionFinished = scaffoldState.isSessionFinished
    )

    // Android 13+ hides the rest-timer notification until the user grants it; ask at first run.
    val permissionContext = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val askedForNotificationPermission by scaffoldTimerViewModel.askedNotificationPermission
        .collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(timerManager, askedForNotificationPermission) {
        if (askedForNotificationPermission) return@LaunchedEffect
        timerManager.timerState.first { it.isRunning }
        scaffoldTimerViewModel.setAskedNotificationPermission(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                permissionContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var showEditConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }

    // P12: both dialogs are the confirm shape and lived in nav/, outside the P4 sweep.
    if (showEditConfirm && logViewModel != null) {
        IronLogConfirmDialog(
            title = EditFinishedSessionTitle,
            body = EditFinishedSessionBody,
            confirmLabel = "Edit",
            icon = Lucide.Pencil,
            // Unlocking a finished session for editing is forward-going, not destructive.
            destructive = false,
            onConfirm = {
                logViewModel.setEditCompletedSession(true)
                showEditConfirm = false
            },
            onDismiss = { showEditConfirm = false }
        )
    }
    pendingDeleteEpochDay?.let { targetEpochDay ->
        if (logViewModel == null) return@let
        val targetDate = remember(targetEpochDay) { LocalDate.ofEpochDay(targetEpochDay) }
        // B13-16: navngiv passet med dagtype og dato, så dialogen ikke kan forveksles med en anden dag.
        val workoutName = listOfNotNull(
            scaffoldState.currentPageDayType?.takeIf {
                it.isNotBlank() && scaffoldState.currentPageDate == targetDate
            },
            targetDate.format(DELETE_DIALOG_DATE_FORMATTER)
        ).joinToString(" · ")
        // UX-010: an unfinished day discards the workout; a finished session is deleted.
        val discard = scaffoldState.hasActiveWorkout && !scaffoldState.isSessionFinished
        IronLogConfirmDialog(
            title = when {
                discard -> "Discard this workout?"
                workoutName.isEmpty() -> "Delete this workout?"
                else -> "Delete $workoutName?"
            },
            body = if (workoutName.isEmpty()) {
                "This will permanently delete all exercises and logged sets for this date. This action cannot be undone."
            } else {
                "This will permanently delete all exercises and logged sets for $workoutName. This action cannot be undone."
            },
            confirmLabel = if (discard) "Discard" else "Delete",
            icon = Lucide.Trash2,
            onConfirm = {
                pendingDeleteEpochDay = null
                logViewModel.deleteWorkout(targetDate)
            },
            onDismiss = { pendingDeleteEpochDay = null }
        )
    }
    val hazeState = remember { HazeState() }

    val selectedTab = when {
        currentDestination?.hierarchy?.any {
            it.hasRoute(Screen.ProgramList::class) || it.hasRoute(Screen.ProgramOverview::class)
        } == true -> BottomNavDestination.Programs
        currentDestination?.hierarchy?.any {
            it.hasRoute(Screen.ExerciseLibrary::class) || it.hasRoute(Screen.EditExercise::class)
        } == true -> BottomNavDestination.Library
        currentDestination?.hierarchy?.any {
            it.hasRoute(Screen.Analytics::class) || it.hasRoute(Screen.AiExport::class)
        } == true -> BottomNavDestination.Analytics
        currentDestination?.hierarchy?.any {
            it.hasRoute(Screen.WorkoutUnified::class)
        } == true -> BottomNavDestination.Log
        else -> null
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null && appChromeVisible(scaffoldState.isSessionFinished)) {
                val isTimerRunning by remember(timerManager) {
                    timerManager.timerState.map { it.isRunning }.distinctUntilChanged()
                }.collectAsStateWithLifecycle(initialValue = timerManager.timerState.value.isRunning)
                val isTimerPillVisible = scaffoldState.isNumpadOpen && isTimerRunning
                val canFinish = scaffoldState.loggedSetCount > 0
                val header = logTopBarHeader(
                    isToday = scaffoldState.currentPageIsToday,
                    periodization = scaffoldState.activeProgramPeriodization,
                    date = scaffoldState.currentPageDate,
                    dayType = scaffoldState.currentPageDayType,
                    isEditingCompletedSession = scaffoldState.isEditingCompletedSession
                )

                WorkoutLogTopBar(
                    title = header.title,
                    subtitle = header.subtitle,
                    state = scaffoldState,
                    canFinish = canFinish,
                    isTimerPillVisible = isTimerPillVisible,
                    liveSessionStatus = liveSessionStatus.takeIf {
                        scaffoldState.hasActiveWorkout && !scaffoldState.isSessionFinished
                    },
                    timerPill = {
                        TopBarTimerPill(
                            timerManager = timerManager,
                            isNumpadOpen = scaffoldState.isNumpadOpen
                        )
                    },
                    onSettingsClick = { navController.navigate(Screen.Settings) },
                    onFinishClick = onFinishClick,
                    onEditTargetsClick = { logViewModel.openTargetEditor() },
                    onEditSetsClick = {
                        if (scaffoldState.isEditingCompletedSession) {
                            logViewModel.setEditCompletedSession(false)
                        } else {
                            showEditConfirm = true
                        }
                    },
                    onDeleteClick = {
                        pendingDeleteEpochDay = (
                            scaffoldState.currentPageDate ?: logViewModel.uiMetaFlow.value.currentPageDate
                        ).toEpochDay()
                    }
                )
            }
        },

        bottomBar = {
            Column {
                WorkoutBottomChrome(
                    logViewModel = logViewModel,
                    scaffoldTimerViewModel = scaffoldTimerViewModel,
                    timerManager = timerManager,
                    scaffoldState = scaffoldState,
                    showBottomBar = showBottomBar,
                    onTimerAdd30 = onTimerAdd30,
                    onTimerSkip = onTimerSkip,
                    onTimerPreset = onTimerPreset,
                    onFinishClick = onFinishClick
                )
                AnimatedVisibility(visible = showBottomBar) {
                    BottomNavBar(
                        selectedTab = selectedTab,
                        onTabClick = { destination ->
                            haptic.perform(TouchRole.TICK)
                            if (destination == selectedTab) {
                                navController.popBackStack(destination.route, inclusive = false)
                            } else {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        hazeState = hazeState
                    )
                }
            }
        }
    ) { innerPadding ->
        // Log (aktiv træning: footers, numpad) beholder fuld bundpadding; øvrige skærme tegner under baren.
        val onLog = currentDestination?.hierarchy?.any { it.hasRoute(Screen.WorkoutUnified::class) } == true
        val navPadding = if (onLog) innerPadding else PaddingValues(top = innerPadding.calculateTopPadding())
        // Owner #35: the bottom bar can be animated away; the system inset still applies.
        val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val navInsetFloor = if (onLog) {
            (navigationBarInset - innerPadding.calculateBottomPadding()).coerceAtLeast(0.dp)
        } else 0.dp
        CompositionLocalProvider(
            LocalBottomBarPadding provides bottomBarContentPadding(
                onLog = onLog,
                showBottomBar = showBottomBar,
                scaffoldBottomPadding = innerPadding.calculateBottomPadding(),
                navigationBarInset = navigationBarInset
            )
        ) {
            TrainingProgramNavHost(
                navController = navController,
                modifier = Modifier
                    .hazeSource(hazeState)
                    .padding(navPadding)
                    .consumeWindowInsets(navPadding)
                    .padding(bottom = navInsetFloor)
            )
        }
    }
}

/** Isolated bottom chrome so 1s timer ticks never recompose IronLogScaffold, BottomNavBar, or NavHost. */
@Composable
private fun WorkoutBottomChrome(
    logViewModel: WorkoutSessionViewModel?,
    scaffoldTimerViewModel: ScaffoldTimerViewModel,
    timerManager: TimerManager,
    scaffoldState: ScaffoldUiState,
    showBottomBar: Boolean,
    onTimerAdd30: () -> Unit,
    onTimerSkip: () -> Unit,
    onTimerPreset: (Int) -> Unit,
    onFinishClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val timerState by timerManager.timerState.collectAsStateWithLifecycle()
    val restDurationFlow = remember(logViewModel, scaffoldTimerViewModel) {
        logViewModel?.uiMetaFlow
            ?.map { it.restTimerDuration }
            ?.distinctUntilChanged()
            ?: scaffoldTimerViewModel.restSeconds
    }
    val restTimerDuration by restDurationFlow.collectAsStateWithLifecycle(initialValue = 180)

    // UX-004: efter 0:00 bliver baren stående og tæller op, indtil næste sæt, "Done" eller 3 min.
    var restDoneStartElapsedMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var restDoneAtLoggedSets by rememberSaveable { mutableIntStateOf(0) }
    var restDoneSecondsAgo by remember(restDoneStartElapsedMs) {
        mutableStateOf(restDoneElapsedSeconds(restDoneStartElapsedMs))
    }
    val latestLoggedSetCount by rememberUpdatedState(scaffoldState.loggedSetCount)

    LaunchedEffect(timerManager) {
        timerManager.onTimerFinished.collect {
            haptic.perform(TouchRole.ALERT)
            restDoneAtLoggedSets = latestLoggedSetCount
            restDoneStartElapsedMs = SystemClock.elapsedRealtime()
            restDoneSecondsAgo = 0
        }
    }
    LaunchedEffect(restDoneStartElapsedMs) {
        val startMs = restDoneStartElapsedMs
        if (startMs == null) {
            restDoneSecondsAgo = null
            return@LaunchedEffect
        }
        while (true) {
            val elapsed = restDoneElapsedSeconds(startMs)
            if (elapsed == null || elapsed >= RestDoneWindowSeconds) {
                restDoneStartElapsedMs = null
                restDoneSecondsAgo = null
                break
            }
            restDoneSecondsAgo = elapsed
            delay(1000L)
        }
    }
    LaunchedEffect(timerState.isRunning, scaffoldState.loggedSetCount) {
        if (restDoneStartElapsedMs != null &&
            restDoneClearedBy(timerState.isRunning, scaffoldState.loggedSetCount, restDoneAtLoggedSets)
        ) {
            restDoneStartElapsedMs = null
            restDoneSecondsAgo = null
        }
    }

    val finishBarVisible = logViewModel != null &&
        finishBarVisible(scaffoldState.hasActiveWorkout, scaffoldState.loggedSetCount, scaffoldState.isNumpadOpen)
    val restMode = restBarMode(
        isRunning = timerState.isRunning,
        doneSecondsAgo = restDoneSecondsAgo,
        numpadOpen = scaffoldState.isNumpadOpen,
        sessionFinished = scaffoldState.isSessionFinished,
        allSetsLogged = scaffoldState.everySetLogged
    )
    val bottomSlot = workoutBottomSlotContent(
        restMode = restMode,
        finishVisible = finishBarVisible && !scaffoldState.isSessionFinished
    )

    WorkoutBottomSlot(
        content = bottomSlot,
        restBar = {
            val effectiveTotalSeconds = timerState.totalSeconds
                .takeIf { it > 0 } ?: restTimerDuration
            RestTimerBar(
                secondsRemaining = timerState.secondsRemaining,
                selectedDuration = effectiveTotalSeconds,
                onPresetSelected = onTimerPreset,
                onAdd30 = onTimerAdd30,
                onSkip = {
                    restDoneStartElapsedMs = null
                    restDoneSecondsAgo = null
                    onTimerSkip()
                },
                remainingMs = if (timerState.isRunning) timerManager::remainingMs else null,
                applyNavigationPadding = !showBottomBar,
                totalSeconds = timerState.totalSeconds,
                doneSecondsAgo = (restMode as? RestBarMode.Finished)?.secondsAgo
            )
        },
        finishBar = {
            FinishWorkoutBar(
                loggedSetCount = scaffoldState.loggedSetCount,
                allSetsLogged = scaffoldState.everySetLogged,
                onFinish = onFinishClick,
                applyNavigationPadding = !showBottomBar
            )
        }
    )
}

/** Routes that own the whole screen: the bottom bar is not drawn; the system inset still applies. */
internal val bottomNavHiddenScreens: List<KClass<*>> = listOf(
    Screen.Settings::class,
    Screen.Backup::class,
    Screen.AiExport::class
)

internal fun bottomNavVisible(
    isOnStandaloneScreen: Boolean,
    isOnEditExercise: Boolean,
    isOnBuilderGraph: Boolean,
    builderNavHidden: Boolean,
    isExerciseCardExpanded: Boolean,
    isExerciseSelection: Boolean = false,
    isSessionFinished: Boolean = false
): Boolean = when {
    // UX-005: øvelsesvalget i builderen er et fokusflow (DESIGN.md regel 10).
    isOnStandaloneScreen || isOnEditExercise || isExerciseSelection -> false
    // UX-011: post-session-rapporten ejer hele skærmen.
    isSessionFinished -> false
    isOnBuilderGraph -> !builderNavHidden
    // Owner #35: an expanded exercise card gives the space to the log grid.
    else -> !isExerciseCardExpanded
}

// A hidden AnimatedVisibility bar leaves a 0-height slot, so innerPadding drops to 0;
// without the inset, Settings/Backup/AiExport bottom content is drawn under the system bar.
internal fun bottomBarContentPadding(
    onLog: Boolean,
    showBottomBar: Boolean,
    scaffoldBottomPadding: Dp,
    navigationBarInset: Dp
): Dp = when {
    onLog -> 0.dp
    showBottomBar -> scaffoldBottomPadding
    else -> scaffoldBottomPadding.coerceAtLeast(navigationBarInset)
}

/** #92e: afslut-baren vises først efter første logget sæt og skjules, mens numpaden er åben. */
internal fun finishBarVisible(hasActiveWorkout: Boolean, loggedSetCount: Int, numpadOpen: Boolean): Boolean =
    hasActiveWorkout && loggedSetCount > 0 && !numpadOpen

/** UX-011: rapporten ejer hele skærmen; skallen tegner hverken top- eller bundbar. */
internal fun appChromeVisible(isSessionFinished: Boolean): Boolean = !isSessionFinished

internal enum class WorkoutBottomSlotContent { None, RestTimer, Finish }

/** UX-004: hvilebaren kører, tæller op efter 0:00, eller er skjult. */
internal sealed interface RestBarMode {
    data object Hidden : RestBarMode
    data object Running : RestBarMode
    data class Finished(val secondsAgo: Int) : RestBarMode
}

private const val WorkoutBottomSlotCrossfadeMs = 180

internal const val WorkoutBottomSlotTag = "workout-bottom-slot"

internal fun restBarMode(
    isRunning: Boolean,
    doneSecondsAgo: Int?,
    numpadOpen: Boolean,
    sessionFinished: Boolean,
    allSetsLogged: Boolean
): RestBarMode = when {
    sessionFinished || numpadOpen -> RestBarMode.Hidden
    isRunning -> RestBarMode.Running
    // Efter sidste sæt ejer afslut-baren pladsen, ikke optællingen.
    doneSecondsAgo != null && doneSecondsAgo <= RestDoneWindowSeconds && !allSetsLogged ->
        RestBarMode.Finished(doneSecondsAgo)
    else -> RestBarMode.Hidden
}

/** UX-004: optællingen ryddes, når næste sæt logges eller en ny hvile starter. */
internal fun restDoneClearedBy(isRunning: Boolean, loggedSetCount: Int, loggedSetsWhenDone: Int): Boolean =
    isRunning || loggedSetCount > loggedSetsWhenDone

/** UX-003: hvad den faste bundplads viser; aldrig to flader på én gang. */
internal fun workoutBottomSlotContent(restMode: RestBarMode, finishVisible: Boolean): WorkoutBottomSlotContent =
    when {
        restMode != RestBarMode.Hidden -> WorkoutBottomSlotContent.RestTimer
        finishVisible -> WorkoutBottomSlotContent.Finish
        else -> WorkoutBottomSlotContent.None
    }

/** UX-003: fast minimumshøjde under et aktivt pas; ved fontScale ≥1,5 vokser slotten med den stablede hvilebar. */
@Composable
internal fun WorkoutBottomSlot(
    content: WorkoutBottomSlotContent,
    restBar: @Composable () -> Unit,
    finishBar: @Composable () -> Unit
) {
    if (content == WorkoutBottomSlotContent.None) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = WorkoutBottomSlotHeight)
            .testTag(WorkoutBottomSlotTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        Crossfade(
            targetState = content,
            animationSpec = if (motionEnabled()) {
                tween(durationMillis = WorkoutBottomSlotCrossfadeMs)
            } else {
                snap()
            },
            label = "workoutBottomSlot"
        ) { slot ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = WorkoutBottomSlotHeight),
                contentAlignment = Alignment.BottomCenter
            ) {
                when (slot) {
                    WorkoutBottomSlotContent.RestTimer -> restBar()
                    WorkoutBottomSlotContent.Finish -> finishBar()
                    WorkoutBottomSlotContent.None -> Unit
                }
            }
        }
    }
}

internal fun countLoggedSets(page: WorkoutPageState?): Int =
    page?.exercises?.sumOf { exercise -> exercise.sets.count { it.isCompleted } } ?: 0

internal data class LiveSessionStatus(
    val loggedSets: Int,
    val totalSets: Int,
    val sessionStartTimeMs: Long = 0L
)

/** UX-26: kompakt live pas-status ("42 min · 9/14 sets" eller "0/14 sets" før første sæt). */
internal fun formatLiveSessionStatus(
    loggedSets: Int,
    totalSets: Int,
    elapsedMinutes: Int?
): String? {
    if (totalSets <= 0) return null
    val setsText = "$loggedSets/$totalSets sets"
    return if (elapsedMinutes != null && elapsedMinutes >= 0) {
        "$elapsedMinutes min · $setsText"
    } else {
        setsText
    }
}

/** LOGIC-008/DS-001: Today-fanens hoved. Titlen er fanens navn, ikke programmet. */
internal data class LogTopBarHeader(val title: String, val subtitle: String?)

internal const val LogTopBarTitle = "Today"
internal const val EditFinishedSessionTitle = "Edit finished session?"
internal const val EditFinishedSessionBody =
    "You can correct weights, reps and RPE, and un-log or delete sets. " +
        "Volume, PR history and next-session targets update when you finish editing."
private const val EditingTopBarTag = "Editing"
private val TOP_BAR_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** LOGIC-008: blok/uge gælder kun i dag; et pas fra en anden dag viser sin egen dato og dagtype. */
internal fun logTopBarHeader(
    isToday: Boolean,
    periodization: ProgramPeriodization?,
    date: LocalDate?,
    dayType: String?,
    isEditingCompletedSession: Boolean
): LogTopBarHeader {
    val editing = EditingTopBarTag.takeIf { isEditingCompletedSession }
    val parts = if (isToday) {
        listOfNotNull(
            periodization?.programName,
            periodization?.let { formatPeriodizationTag(it.blockType.displayName, it.weekInBlock) },
            editing
        )
    } else {
        listOfNotNull(
            date?.format(TOP_BAR_DATE_FORMATTER),
            dayType?.takeIf { it.isNotBlank() },
            editing
        )
    }
    return LogTopBarHeader(LogTopBarTitle, parts.joinToString(" · ").takeIf { it.isNotEmpty() })
}

/** UX-010: a finished session is deleted; an unfinished day is discarded. */
internal enum class WorkoutDestructiveAction { Delete, Discard }

internal val WorkoutDestructiveAction.menuLabel: String
    get() = if (this == WorkoutDestructiveAction.Discard) "Discard workout" else "Delete workout"

internal fun workoutDestructiveAction(state: ScaffoldUiState): WorkoutDestructiveAction? = when {
    state.isEditingCompletedSession && state.canDeleteWorkout -> WorkoutDestructiveAction.Delete
    state.hasActiveWorkout && !state.isSessionFinished -> WorkoutDestructiveAction.Discard
    state.canDeleteWorkout -> WorkoutDestructiveAction.Delete
    else -> null
}

@Composable
internal fun WorkoutLogTopBar(
    title: String,
    subtitle: String?,
    state: ScaffoldUiState,
    canFinish: Boolean,
    timerSecondsRemaining: Int? = null,
    onSettingsClick: () -> Unit,
    onFinishClick: () -> Unit,
    onEditTargetsClick: () -> Unit,
    onEditSetsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    timerPill: (@Composable () -> Unit)? = null,
    isTimerPillVisible: Boolean = false,
    liveSessionStatus: LiveSessionStatus? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val collapseSettingsIntoMenu = shouldCollapseTopBarSettings(
        isEditingCompletedSession = state.isEditingCompletedSession,
        hasTimerPill = isTimerPillVisible || timerSecondsRemaining != null,
        fontScale = LocalDensity.current.fontScale
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CompactIndustrialTopBar(
                title = title,
                subtitle = subtitle,
                // DS-001/DESIGN.md:324: Today er en rodfane og bærer derfor 32 sp-titlen, ikke underskærmens 18 sp.
                titleStyle = MaterialTheme.typography.displaySmall,
                actions = {
                    if (state.isEditingCompletedSession) {
                        IronLogPrimaryButton(
                            text = "Done",
                            onClick = onEditSetsClick,
                            height = SecondaryActionHeight,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        )
                    }
                    if (timerPill != null) {
                        timerPill()
                    } else if (timerSecondsRemaining != null) {
                        TimerPillBadge(timerSecondsRemaining)
                    }
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IronLogOverflowMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (state.hasActiveWorkout && canFinish) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Finish workout",
                                            fontWeight = FontWeight(650),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onFinishClick()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Weekly muscle targets") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Tune,
                                        null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onEditTargetsClick()
                                }
                            )
                            // R4/PSM-12: Edit sets vises når sessionen kan redigeres.
                            if (state.canEditSets) {
                                DropdownMenuItem(
                                    text = {
                                        Text(if (state.isEditingCompletedSession) "Done editing" else "Edit sets")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (state.isEditingCompletedSession) Lucide.Check else Lucide.Pencil,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onEditSetsClick()
                                    }
                                )
                            }
                            if (collapseSettingsIntoMenu) {
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Settings,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onSettingsClick()
                                    }
                                )
                            }
                            // UX-010: deletion needs a deliberate unlock via Edit sets; an unfinished day
                            // shares the slot for discarding the session it already logged.
                            val destructiveAction = workoutDestructiveAction(state)
                            if (destructiveAction != null) {
                                if (collapseSettingsIntoMenu) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            destructiveAction.menuLabel,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Trash2,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onDeleteClick()
                                    }
                                )
                            }
                        }
                    }
                    if (!collapseSettingsIntoMenu) {
                        SettingsTopBarAction(onClick = onSettingsClick)
                    }
                }
            )
            if (liveSessionStatus != null && state.hasActiveWorkout && !state.isSessionFinished) {
                LiveSessionStatusLine(status = liveSessionStatus)
            }
        }
    }
}

@Composable
private fun LiveSessionStatusLine(
    status: LiveSessionStatus,
    nowMillisProvider: () -> Long = System::currentTimeMillis
) {
    var nowMs by remember(status.sessionStartTimeMs) { mutableLongStateOf(nowMillisProvider()) }
    LaunchedEffect(status.sessionStartTimeMs) {
        if (status.sessionStartTimeMs <= 0L) return@LaunchedEffect
        while (true) {
            nowMs = nowMillisProvider()
            delay(15_000L)
        }
    }
    val elapsedMinutes = if (status.sessionStartTimeMs > 0L) {
        ((nowMs - status.sessionStartTimeMs) / 60_000L).toInt().coerceAtLeast(0)
    } else {
        null
    }
    val label = formatLiveSessionStatus(status.loggedSets, status.totalSets, elapsedMinutes) ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
internal fun BottomNavBar(
    selectedTab: BottomNavDestination?,
    onTabClick: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    BoxWithConstraints(modifier = modifier) {
        val labelStyle = MaterialTheme.typography.labelSmall
        val labelMeasurer = rememberTextMeasurer()
        val labelMinFontSize = NavLabelMinFontSize
        val density = LocalDensity.current
        val labelBudgetPx = with(density) {
            ((maxWidth - NavLabelSlotBudget) / bottomNavItems.size).toPx()
        }
        val labelFontSize = remember(labelStyle, labelMinFontSize, labelBudgetPx, density.fontScale) {
            sharedNavLabelFontSize(
                labels = bottomNavItems.map { it.label },
                maxFontSize = labelStyle.fontSize,
                minFontSize = labelMinFontSize,
                budgetPx = labelBudgetPx,
                measureWidthPx = { text, fontSize ->
                    labelMeasurer.measure(
                        text = AnnotatedString(text),
                        style = labelStyle.copy(
                            fontSize = fontSize,
                            fontWeight = FontWeight(650),
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width.toFloat()
                }
            )
        }
        val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
        val hairlineColor = CardHairline
        val navSurface = MaterialTheme.colorScheme.surfaceContainer
        val selectedIconColor = if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else navigationBlue
        val selectedTextColor = if (isDark) MaterialTheme.colorScheme.primary else navigationBlue
        val indicatorColor = if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
        val navModifier = Modifier
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeMaterials.ultraThick(navSurface)
                    )
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val stroke = 1.dp.toPx()
                val y = stroke / 2f
                val start = Offset(0f, y)
                val end = Offset(size.width, y)
                onDrawWithContent {
                    drawContent()
                    drawLine(
                        color = hairlineColor,
                        start = start,
                        end = end,
                        strokeWidth = stroke
                    )
                }
            }
        NavigationBar(
            modifier = navModifier,
            containerColor = if (hazeState != null) {
                navSurface.copy(alpha = BottomNavHazeOverlayAlpha)
            } else {
                navSurface.copy(alpha = BottomNavOpaqueAlpha)
            },
            tonalElevation = 0.dp
        ) {
            bottomNavItems.forEach { destination ->
                val isSelected = destination == selectedTab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabClick(destination) },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            // design-rules:allow GRID-4dp — R8:UI-007 2dp label inset prevents 1.3x edge clipping
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = labelStyle.copy(
                                fontSize = labelFontSize,
                                fontWeight = if (isSelected) FontWeight(650) else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedIconColor,
                        selectedTextColor = selectedTextColor,
                        indicatorColor = indicatorColor,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

/** UI-002: én fælles labelstørrelse — den største, hvor ALLE labels passer, ikke én pr. label. */
internal fun sharedNavLabelFontSize(
    labels: List<String>,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    budgetPx: Float,
    measureWidthPx: (String, TextUnit) -> Float
): TextUnit {
    if (labels.isEmpty() || budgetPx <= 0f) return minFontSize
    if (labels.all { measureWidthPx(it, maxFontSize) <= budgetPx }) return maxFontSize
    var candidate = maxFontSize.value
    while (candidate > minFontSize.value) {
        candidate = (candidate - LabelFontStepSp).coerceAtLeast(minFontSize.value)
        val sized = candidate.sp
        if (labels.all { measureWidthPx(it, sized) <= budgetPx }) return sized
    }
    return minFontSize
}

/** Flyt Settings ind i ⋮-menuen når Done, hviletimer-pille eller stor skrift kolliderer med ⋮ + ⚙ (UX-25). */
internal fun shouldCollapseTopBarSettings(
    isEditingCompletedSession: Boolean,
    hasTimerPill: Boolean,
    fontScale: Float
): Boolean = isEditingCompletedSession || hasTimerPill || fontScale >= 1.3f

private const val BottomNavOpaqueAlpha = 0.96f
private const val BottomNavHazeOverlayAlpha = 0.85f

/** Bredde uden for labels: M3-barens kant og 8 dp mellem fem faner plus 2 dp luft på hver side af hver label (≈ 68 dp). */
private val NavLabelSlotBudget = 72.dp
private const val LabelFontStepSp = 0.5f
