package com.example.mymenuapp.nav

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.LocalAppSnackbarHostState
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DELETE_DIALOG_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val EMPTY_SCAFFOLD_STATE_FLOW = flowOf(ScaffoldUiState())
private val EMPTY_LIVE_STATUS_FLOW = flowOf<LiveSessionStatus?>(null)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun shouldPromptNotificationRationale(
    sdkInt: Int,
    hasPermission: Boolean,
    shouldShowRationale: Boolean
): Boolean = sdkInt >= Build.VERSION_CODES.TIRAMISU && !hasPermission && shouldShowRationale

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

    val scaffoldTimerViewModel: ScaffoldTimerViewModel = hiltViewModel()
    val timerManager = scaffoldTimerViewModel.timerManager
    val undoActionDispatcher = scaffoldTimerViewModel.undoActionDispatcher
    val onTimerAdd30 = remember(timerManager) { { timerManager.addTime(30) } }
    val onTimerSkip = remember(scaffoldTimerViewModel) { { scaffoldTimerViewModel.skipTimer() } }
    val onTimerQuickAdjust = remember(scaffoldTimerViewModel) {
        { deltaSeconds: Int -> scaffoldTimerViewModel.adjustTimer(deltaSeconds) }
    }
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
    val appSnackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(undoActionDispatcher, appSnackbarHostState) {
        undoActionDispatcher.requests.collect { req ->
            var performed = false
            try {
                val result = appSnackbarHostState.showSnackbar(
                    message = req.message,
                    actionLabel = req.actionLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    performed = true
                    undoActionDispatcher.performUndo(req.actionId)
                }
            } finally {
                if (!performed) {
                    undoActionDispatcher.dismiss(req.actionId)
                }
            }
        }
    }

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

    val density = LocalDensity.current
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val configuration = LocalConfiguration.current
    val windowHeightDp = with(density) { windowHeightPx.toDp() }
        .takeIf { it > 0.dp }
        ?: configuration.screenHeightDp.dp
    val effectiveViewportHeight = effectiveViewportHeightDp(windowHeightDp, density.fontScale)

    val showBottomBar = bottomNavVisible(
        isOnStandaloneScreen = isOnStandaloneScreen,
        isOnEditExercise = isOnEditExercise,
        isExerciseCardExpanded = scaffoldState.isExerciseCardExpanded,
        isExerciseSelection = isExerciseSelection,
        isSessionFinished = scaffoldState.isSessionFinished,
        isNumpadOpen = scaffoldState.isNumpadOpen,
        effectiveViewportHeight = effectiveViewportHeight
    )
    val windowWidthDp = rememberWindowWidthDp()
    val useNavigationRail = shouldUseNavigationRail(windowWidthDp = windowWidthDp, showBottomBar = showBottomBar)
    val showBottomBarSurface = showBottomBar && !useNavigationRail

    val permissionContext = LocalContext.current
    LifecycleResumeEffect(timerManager, scaffoldTimerViewModel) {
        if (timerManager.timerState.value.isRunning) {
            scaffoldTimerViewModel.ensureForegroundServiceRunning()
        }
        onPauseOrDispose { }
    }

    // Android 13+ skjuler hvile-notifikationen indtil tilladelsen gives; vis rationale ved behov og gem først i callback.
    var showNotificationRationale by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        scaffoldTimerViewModel.setAskedNotificationPermission(true)
    }
    val askedForNotificationPermission by scaffoldTimerViewModel.askedNotificationPermission
        .collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(timerManager, askedForNotificationPermission) {
        if (askedForNotificationPermission != false) return@LaunchedEffect
        timerManager.timerState.first { it.isRunning }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            scaffoldTimerViewModel.setAskedNotificationPermission(true)
            return@LaunchedEffect
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            permissionContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            scaffoldTimerViewModel.setAskedNotificationPermission(true)
            return@LaunchedEffect
        }
        val shouldShowRationale = permissionContext.findActivity()?.let { activity ->
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } == true
        if (shouldPromptNotificationRationale(Build.VERSION.SDK_INT, hasPermission, shouldShowRationale)) {
            showNotificationRationale = true
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showNotificationRationale) {
        IronLogConfirmDialog(
            title = "Rest timer notifications",
            body = "Allow notifications so countdown and next-set alerts appear on your lock screen while you rest.",
            confirmLabel = "Allow",
            dismissLabel = "Not now",
            destructive = false,
            icon = Lucide.Bell,
            onConfirm = {
                showNotificationRationale = false
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDismiss = {
                showNotificationRationale = false
                scaffoldTimerViewModel.setAskedNotificationPermission(true)
            }
        )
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
    val onLog = isOnWorkoutGraph
    val useHaze = shouldUseBottomNavHaze(showBottomBar = showBottomBarSurface, onLog = onLog)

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
    val onNavItemClick: (BottomNavDestination) -> Unit = { destination ->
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
    }

    CompositionLocalProvider(LocalAppSnackbarHostState provides appSnackbarHostState) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                IronLogNavigationRail(
                    selectedTab = selectedTab,
                    onTabClick = onNavItemClick
                )
            }
            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentWindowInsets = if (useNavigationRail) {
                    ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                } else {
                    ScaffoldDefaults.contentWindowInsets
                },
                snackbarHost = { IronLogSnackbarHost(hostState = appSnackbarHostState) },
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
                                isNumpadOpen = scaffoldState.isNumpadOpen,
                                onClick = {
                                    val date = scaffoldState.currentPageDate
                                        ?: logViewModel.uiMetaFlow.value.currentPageDate
                                    logViewModel.commitActiveInput(date)
                                }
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
                        showBottomBar = showBottomBarSurface,
                        onTimerAdd30 = onTimerAdd30,
                        onTimerSkip = onTimerSkip,
                        onTimerPreset = onTimerPreset,
                        onTimerQuickAdjust = onTimerQuickAdjust,
                        onFinishClick = onFinishClick
                    )
                    AnimatedVisibility(visible = showBottomBarSurface) {
                        BottomNavBar(
                            selectedTab = selectedTab,
                            onTabClick = onNavItemClick,
                            hazeState = hazeState.takeIf { useHaze }
                        )
                    }
                }
            }
        ) { innerPadding ->
            // Log (aktiv træning: footers, numpad) beholder fuld bundpadding; PostSessionFlashScreen og øvrige håndterer selv.
            val padBottomInScaffold = onLog && !scaffoldState.isSessionFinished
            val navPadding = if (padBottomInScaffold) {
                innerPadding
            } else {
                PaddingValues(top = innerPadding.calculateTopPadding())
            }
            // Owner #35: the bottom bar can be animated away; the system inset still applies.
            val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val navInsetFloor = if (padBottomInScaffold) {
                (navigationBarInset - innerPadding.calculateBottomPadding()).coerceAtLeast(0.dp)
            } else 0.dp
            CompositionLocalProvider(
                LocalBottomBarPadding provides bottomBarContentPadding(
                    onLog = onLog,
                    showBottomBar = showBottomBarSurface,
                    scaffoldBottomPadding = innerPadding.calculateBottomPadding(),
                    navigationBarInset = navigationBarInset
                )
            ) {
                TrainingProgramNavHost(
                    navController = navController,
                    pendingDeepLinkHolder = scaffoldTimerViewModel.pendingDeepLinkHolder,
                    hasActiveWorkout = scaffoldState.hasActiveWorkout,
                    loggedSetCount = scaffoldState.loggedSetCount,
                    appSnackbarHostState = appSnackbarHostState,
                    onSaveAiCoachDraft = scaffoldTimerViewModel::saveAiCoachDraft,
                    onConsumeAiCoachDraft = scaffoldTimerViewModel::consumeAiCoachDraft,
                    modifier = Modifier
                        .then(if (useHaze) Modifier.hazeSource(hazeState) else Modifier)
                        .padding(navPadding)
                        .consumeWindowInsets(navPadding)
                        .padding(bottom = navInsetFloor)
                )
            }
        }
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
    onTimerQuickAdjust: (Int) -> Unit,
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

    val finishVisible = logViewModel != null &&
        finishBarVisible(
            hasActiveWorkout = scaffoldState.hasActiveWorkout,
            everySetLogged = scaffoldState.everySetLogged,
            numpadOpen = scaffoldState.isNumpadOpen
        )
    val restMode = restBarMode(
        isRunning = timerState.isRunning,
        doneSecondsAgo = restDoneSecondsAgo,
        numpadOpen = scaffoldState.isNumpadOpen,
        sessionFinished = scaffoldState.isSessionFinished,
        allSetsLogged = scaffoldState.everySetLogged
    )
    val bottomSlot = workoutBottomSlotContent(
        restMode = restMode,
        finishVisible = finishVisible && !scaffoldState.isSessionFinished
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
                doneSecondsAgo = (restMode as? RestBarMode.Finished)?.secondsAgo,
                onQuickAdjust = onTimerQuickAdjust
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

/** #145.2 / AP-12: afslut-baren vises først, når alle sæt er logget, og skjules ved åben numpad. */
internal fun finishBarVisible(
    hasActiveWorkout: Boolean,
    everySetLogged: Boolean,
    numpadOpen: Boolean
): Boolean = hasActiveWorkout && everySetLogged && !numpadOpen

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
