package com.example.mymenuapp.nav

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.mymenuapp.BuildConfig
import com.example.mymenuapp.PendingDeepLink
import com.example.mymenuapp.PendingDeepLinkHolder
import com.example.mymenuapp.ShortcutTarget
import com.example.mymenuapp.ui.screens.analytics.AiExportScreen
import com.example.mymenuapp.ui.screens.analytics.AnalyticsViewModel
import com.example.mymenuapp.ui.screens.analytics.ProgressScreen
import com.example.mymenuapp.ui.screens.backup.BackupScreen
import com.example.mymenuapp.ui.screens.settings.SettingsScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import com.example.mymenuapp.ui.theme.motionEnabled
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val RootTabFadeMs = 150
private const val SubScreenTransitionMs = 180

internal sealed interface DeepLinkOutcome {
    data object FocusWorkout : DeepLinkOutcome
    data class NavigateToShortcut(val target: ShortcutTarget) : DeepLinkOutcome
    data class NavigateToAiExport(val importText: String) : DeepLinkOutcome
    data class DeferAiCoachImport(val importText: String) : DeepLinkOutcome
}

internal fun resolveDeepLinkOutcome(
    deepLink: PendingDeepLink,
    hasActiveWorkout: Boolean,
    loggedSetCount: Int
): DeepLinkOutcome = when (deepLink) {
    PendingDeepLink.FocusActiveWorkout -> DeepLinkOutcome.FocusWorkout
    is PendingDeepLink.Shortcut -> DeepLinkOutcome.NavigateToShortcut(deepLink.target)
    is PendingDeepLink.AiCoachImport -> {
        if (hasActiveWorkout && loggedSetCount > 0) {
            DeepLinkOutcome.DeferAiCoachImport(deepLink.text)
        } else {
            DeepLinkOutcome.NavigateToAiExport(deepLink.text)
        }
    }
}

private fun NavDestination?.isRootTab(entry: NavBackStackEntry): Boolean {
    if (this == null) return false
    if (hasRoute(Screen.WorkoutUnified::class) ||
        hasRoute(Screen.ProgramList::class) ||
        hasRoute(Screen.Analytics::class)
    ) {
        return true
    }
    if (hasRoute(Screen.ExerciseLibrary::class)) {
        val isSelection = runCatching {
            entry.toRoute<Screen.ExerciseLibrary>().isSelectionMode
        }.getOrDefault(false)
        return !isSelection
    }
    return false
}

private fun navigateToRootTab(navController: NavHostController, route: Any) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

// #38: brand-vælgerens Edit åbner editoren; øvelsesrækken åbner historikken (UX-022).
internal fun exerciseEditorHandler(navigate: (Screen.EditExercise) -> Unit): (Long) -> Unit =
    { exerciseId -> navigate(Screen.EditExercise(exerciseId = exerciseId)) }

@Composable
fun TrainingProgramNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    pendingDeepLinkHolder: PendingDeepLinkHolder? = null,
    hasActiveWorkout: Boolean = false,
    loggedSetCount: Int = 0,
    appSnackbarHostState: SnackbarHostState? = null,
    onSaveAiCoachDraft: (String) -> Unit = {},
    onConsumeAiCoachDraft: () -> String? = { null }
) {
    val motion = motionEnabled()
    val motionState by rememberUpdatedState(motion)
    val latestHasActiveWorkout by rememberUpdatedState(hasActiveWorkout)
    val latestLoggedSetCount by rememberUpdatedState(loggedSetCount)
    val latestSnackbarHostState by rememberUpdatedState(appSnackbarHostState)
    val latestSaveAiCoachDraft by rememberUpdatedState(onSaveAiCoachDraft)
    val deepLinkSnackbarScope = rememberCoroutineScope()

    if (pendingDeepLinkHolder != null) {
        LaunchedEffect(pendingDeepLinkHolder, navController) {
            pendingDeepLinkHolder.pendingDeepLink.collect { deepLink ->
                if (deepLink == null) return@collect
                val outcome = resolveDeepLinkOutcome(
                    deepLink = deepLink,
                    hasActiveWorkout = latestHasActiveWorkout,
                    loggedSetCount = latestLoggedSetCount
                )
                pendingDeepLinkHolder.consume(deepLink)
                when (outcome) {
                    DeepLinkOutcome.FocusWorkout -> {
                        navigateToRootTab(navController, Screen.WorkoutUnified)
                        runCatching {
                            navController.getBackStackEntry<Screen.WorkoutUnified>()
                                .savedStateHandle[NavResults.FOCUS_ACTIVE_WORKOUT] = true
                        }
                    }
                    is DeepLinkOutcome.NavigateToShortcut -> when (outcome.target) {
                        ShortcutTarget.TODAY -> navigateToRootTab(navController, Screen.WorkoutUnified)
                        ShortcutTarget.LOG_BODYWEIGHT -> {
                            navigateToRootTab(navController, Screen.Analytics)
                            runCatching {
                                navController.getBackStackEntry<Screen.Analytics>()
                                    .savedStateHandle[NavResults.OPEN_BODYWEIGHT_SHEET] = true
                            }
                        }
                        ShortcutTarget.AI_COACH -> {
                            navigateToRootTab(navController, Screen.Analytics)
                            navController.navigate(Screen.AiExport(programId = -1L)) {
                                launchSingleTop = true
                            }
                        }
                    }
                    is DeepLinkOutcome.NavigateToAiExport -> {
                        latestSaveAiCoachDraft(outcome.importText)
                        navigateToRootTab(navController, Screen.Analytics)
                        navController.navigate(Screen.AiExport(programId = -1L)) {
                            launchSingleTop = true
                        }
                        runCatching {
                            navController.getBackStackEntry<Screen.AiExport>()
                                .savedStateHandle[NavResults.AI_COACH_DRAFT_TEXT] = outcome.importText
                        }
                    }
                    is DeepLinkOutcome.DeferAiCoachImport -> {
                        latestSaveAiCoachDraft(outcome.importText)
                        runCatching {
                            navController.getBackStackEntry<Screen.WorkoutUnified>()
                                .savedStateHandle[NavResults.AI_COACH_DRAFT_TEXT] = outcome.importText
                        }
                        val host = latestSnackbarHostState
                        if (host != null) {
                            deepLinkSnackbarScope.launch {
                                val result = host.showSnackbar(
                                    message = "AI response saved to AI Coach",
                                    actionLabel = "Open",
                                    duration = SnackbarDuration.Long
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    navigateToRootTab(navController, Screen.Analytics)
                                    navController.navigate(Screen.AiExport(programId = -1L)) {
                                        launchSingleTop = true
                                    }
                                    runCatching {
                                        navController.getBackStackEntry<Screen.AiExport>()
                                            .savedStateHandle[NavResults.AI_COACH_DRAFT_TEXT] = outcome.importText
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.WorkoutUnified,
        modifier = modifier,
        enterTransition = {
            if (!motionState) {
                EnterTransition.None
            } else if (initialState.destination.isRootTab(initialState) &&
                targetState.destination.isRootTab(targetState)
            ) {
                fadeIn(tween(RootTabFadeMs))
            } else {
                slideInHorizontally(tween(SubScreenTransitionMs)) { it / 8 } +
                    fadeIn(tween(SubScreenTransitionMs))
            }
        },
        exitTransition = {
            if (!motionState) {
                ExitTransition.None
            } else if (initialState.destination.isRootTab(initialState) &&
                targetState.destination.isRootTab(targetState)
            ) {
                fadeOut(tween(RootTabFadeMs))
            } else {
                slideOutHorizontally(tween(SubScreenTransitionMs)) { -it / 8 } +
                    fadeOut(tween(SubScreenTransitionMs))
            }
        },
        popEnterTransition = {
            if (!motionState) {
                EnterTransition.None
            } else if (initialState.destination.isRootTab(initialState) &&
                targetState.destination.isRootTab(targetState)
            ) {
                fadeIn(tween(RootTabFadeMs))
            } else {
                slideInHorizontally(tween(SubScreenTransitionMs)) { -it / 8 } +
                    fadeIn(tween(SubScreenTransitionMs))
            }
        },
        popExitTransition = {
            if (!motionState) {
                ExitTransition.None
            } else if (initialState.destination.isRootTab(initialState) &&
                targetState.destination.isRootTab(targetState)
            ) {
                fadeOut(tween(RootTabFadeMs))
            } else {
                slideOutHorizontally(tween(SubScreenTransitionMs)) { it / 8 } +
                    fadeOut(tween(SubScreenTransitionMs))
            }
        }
    ) {
        // ── LOG ──────────────────────────────────────────────────────────────
        composable<Screen.WorkoutUnified> { backStackEntry ->
            val viewModel: WorkoutSessionViewModel = hiltViewModel()
            val savedStateHandle = backStackEntry.savedStateHandle

            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<List<Long>?>(NavResults.SELECTED_EXERCISES, null)
                    .collectLatest { ids ->
                        if (ids.isNullOrEmpty()) return@collectLatest
                        val date = savedStateHandle.get<Long>(NavResults.SELECTED_EXERCISES_DATE)
                            ?.let { LocalDate.ofEpochDay(it) }
                            ?: viewModel.state.value.currentPageDate
                        savedStateHandle.remove<List<Long>>(NavResults.SELECTED_EXERCISES)
                        viewModel.addExercisesToWorkout(ids, date)
                    }
            }
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow(NavResults.FOCUS_ACTIVE_WORKOUT, false)
                    .collectLatest { shouldFocus ->
                        if (!shouldFocus) return@collectLatest
                        savedStateHandle[NavResults.FOCUS_ACTIVE_WORKOUT] = false
                        viewModel.refreshToday()
                        viewModel.requestScrollToToday()
                    }
            }
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<Long?>(NavResults.NAVIGATE_TO_WORKOUT_DATE, null)
                    .collectLatest { epochDay ->
                        if (epochDay == null) return@collectLatest
                        savedStateHandle.remove<Long>(NavResults.NAVIGATE_TO_WORKOUT_DATE)
                        viewModel.requestScrollToDate(LocalDate.ofEpochDay(epochDay))
                    }
            }
            var createdExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<Long?>(NavResults.CREATED_EXERCISE_ID, null)
                    .collectLatest { id ->
                        if (id == null) return@collectLatest
                        createdExerciseId = id
                        savedStateHandle.remove<Long>(NavResults.CREATED_EXERCISE_ID)
                        savedStateHandle.remove<String>(NavResults.SAVED_EXERCISE_NAME)
                    }
            }
            WorkoutCalendarScreen(
                viewModel = viewModel,
                onNavigateToBackup = { navController.navigate(Screen.Backup) },
                onCreateExercise = {
                    navController.navigate(Screen.EditExercise(exerciseId = -1L))
                },
                onEditExercise = { exerciseId ->
                    navController.navigate(Screen.EditExercise(exerciseId = exerciseId))
                },
                onCreateProgram = {
                    // ProgramList både viser eksisterende programmer og tilbyder at oprette et nyt.
                    navigateToRootTab(navController, Screen.ProgramList)
                },
                onCurrentDateChanged = { date ->
                    savedStateHandle[NavResults.SELECTED_EXERCISES_DATE] = date.toEpochDay()
                },
                createdExerciseId = createdExerciseId,
                onConsumeCreatedExerciseId = { createdExerciseId = null }
            )
        }
        composable<Screen.ProgramList> {
            TrainingProgramListScreen(
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onNavigateToToday = { navigateToRootTab(navController, Screen.WorkoutUnified) },
                onNavigateToProgramBuilder = { programId ->
                    navController.navigate(Screen.ProgramOverview(programId = programId))
                },
                onCreateNewProgram = {
                    navController.navigate(Screen.ProgramOverview(programId = -1L))
                }
            )
        }

        composable<Screen.ProgramOverview> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ProgramOverview>()
            val viewModel: ProgramBuilderViewModel = hiltViewModel()

            LaunchedEffect(route.programId) {
                if (route.programId != -1L) {
                    viewModel.loadProgram(route.programId)
                } else {
                    viewModel.resetForNewProgram()
                }
            }

            ProgramBuilderScreen(
                onBack = { navController.popBackStack() },
                onActivateProgram = { _ ->
                    navController.popBackStack(Screen.ProgramList, inclusive = false)
                },
                navController = navController,
                onNavigateToLog = {
                    navigateToRootTab(navController, Screen.WorkoutUnified)
                },
                viewModel = viewModel
            )
        }

        composable<Screen.Analytics> { backStackEntry ->
            val analyticsViewModel: AnalyticsViewModel = hiltViewModel()
            LaunchedEffect(Unit) {
                backStackEntry.savedStateHandle.getStateFlow(NavResults.OPEN_BODYWEIGHT_SHEET, false)
                    .collectLatest { shouldOpen ->
                        if (!shouldOpen) return@collectLatest
                        backStackEntry.savedStateHandle[NavResults.OPEN_BODYWEIGHT_SHEET] = false
                        analyticsViewModel.openBodyweightSheet()
                    }
            }
            ProgressScreen(
                onNavigateToAiExport = { fromDate, toDate, exerciseIds ->
                    navController.navigate(
                        Screen.AiExport(
                            programId = -1L,
                            fromDate = fromDate.toString(),
                            toDate = toDate.toString(),
                            keyLiftIds = exerciseIds
                        )
                    )
                },
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onNavigateToLog = {
                    navigateToRootTab(navController, Screen.WorkoutUnified)
                },
                onNavigateToWorkoutDate = { date ->
                    navigateToRootTab(navController, Screen.WorkoutUnified)
                    runCatching {
                        navController.getBackStackEntry<Screen.WorkoutUnified>()
                            .savedStateHandle[NavResults.NAVIGATE_TO_WORKOUT_DATE] = date.toEpochDay()
                    }
                },
                viewModel = analyticsViewModel
            )
        }

        composable<Screen.Backup> {
            BackupScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.Settings> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToBackup = { navController.navigate(Screen.Backup) },
                onNavigateToAiExport = { navController.navigate(Screen.AiExport(programId = -1L)) },
                appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            )
        }

        composable<Screen.AiExport> { backStackEntry ->
            val pendingDraft = remember(backStackEntry) { onConsumeAiCoachDraft() }
            if (pendingDraft != null && !backStackEntry.savedStateHandle.contains(NavResults.AI_COACH_DRAFT_TEXT)) {
                backStackEntry.savedStateHandle[NavResults.AI_COACH_DRAFT_TEXT] = pendingDraft
            }
            AiExportScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.ExerciseLibrary> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ExerciseLibrary>()
            val isBatchAddMode = route.isSelectionMode
            var savedExerciseName by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                backStackEntry.savedStateHandle
                    .getStateFlow<String?>(NavResults.SAVED_EXERCISE_NAME, null)
                    .collectLatest { name ->
                        if (name != null) {
                            savedExerciseName = name
                            backStackEntry.savedStateHandle.remove<String>(NavResults.SAVED_EXERCISE_NAME)
                        }
                    }
            }
            val openExerciseEditor = exerciseEditorHandler { navController.navigate(it) }
            ExerciseLibraryScreen(
                isBatchAddMode = isBatchAddMode,
                savedExerciseName = savedExerciseName,
                onConsumeSavedExercise = { savedExerciseName = null },
                hasPendingSavedResult = { backStackEntry.savedStateHandle.contains(NavResults.SAVED_EXERCISE_NAME) },
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onBack = { navController.popBackStack() },
                onEditExerciseClick = openExerciseEditor,
                onBatchAdd = { selectedIds ->
                    if (route.isSelectionMode) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            NavResults.SELECTED_EXERCISES,
                            selectedIds
                        )
                        navController.popBackStack()
                    }
                },
                onAddExerciseClick = {
                    navController.navigate(Screen.EditExercise(exerciseId = -1L))
                },
                navController = navController
            )
        }
        composable<Screen.EditExercise> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.EditExercise>()
            EditExerciseScreen(
                exerciseId = route.exerciseId,
                onBack = { navController.popBackStack() },
                navController = navController,
                onSaved = { name ->
                    if (route.exerciseId == -1L) {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(NavResults.SAVED_EXERCISE_NAME, name)
                    }
                    navController.popBackStack()
                }
            )
        }
    }
}
