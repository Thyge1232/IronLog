package com.example.mymenuapp.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.mymenuapp.ui.screens.analytics.AiExportScreen
import com.example.mymenuapp.ui.screens.analytics.ProgressScreen
import com.example.mymenuapp.ui.screens.backup.BackupScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import com.example.mymenuapp.ui.screens.settings.SettingsScreen
import com.example.mymenuapp.BuildConfig

// #38: brand-vælgerens Edit og øvelsesrækken åbner samme editor; testen bruger samme handler.
internal fun exerciseEditorHandler(navigate: (Screen.EditExercise) -> Unit): (Long) -> Unit =
    { exerciseId -> navigate(Screen.EditExercise(exerciseId = exerciseId)) }

@Composable
fun TrainingProgramNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.WorkoutUnified,
        modifier = modifier
    ) {
        // ── LOG ──────────────────────────────────────────────────────────────
        composable<Screen.WorkoutUnified> { backStackEntry ->
            val viewModel: WorkoutSessionViewModel = hiltViewModel()
            val savedStateHandle = backStackEntry.savedStateHandle

            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<List<Long>?>("selected_exercises", null)
                    .collectLatest { ids ->
                        if (ids.isNullOrEmpty()) return@collectLatest
                        val date = savedStateHandle.get<Long>("selected_exercises_date")
                            ?.let { LocalDate.ofEpochDay(it) }
                            ?: viewModel.state.value.currentPageDate
                        savedStateHandle.remove<List<Long>>("selected_exercises")
                        viewModel.addExercisesToWorkout(ids, date)
                    }
            }
            // IL-133: navnet på en ny øvelse fra editoren; S02 giver skærmen en parameter og sender den videre.
            // rememberSaveable: navnet må ikke gå tabt, hvis skærmen roterer, før det er valgt.
            var savedExerciseName by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<String?>("saved_exercise_name", null)
                    .collectLatest { name ->
                        if (name == null) return@collectLatest
                        savedExerciseName = name
                        savedStateHandle.remove<String>("saved_exercise_name")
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
                    navController.navigate(Screen.ProgramList)
                },
                onCurrentDateChanged = { date ->
                    savedStateHandle["selected_exercises_date"] = date.toEpochDay()
                },
                savedExerciseName = savedExerciseName,
                onConsumeSavedExercise = { savedExerciseName = null }
            )
        }
        composable<Screen.ProgramList> {
            TrainingProgramListScreen(
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onNavigateToProgramBuilder = { programId ->
                    navController.navigate(Screen.ProgramOverview(programId = programId))
                },
                onCreateNewProgram = {
                    navController.navigate(Screen.ProgramOverview(programId = -1L))
                },
                onStartWorkout = { _ ->
                    navController.navigate(Screen.WorkoutUnified) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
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
                    navController.navigate(Screen.WorkoutUnified) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                viewModel = viewModel
            )
        }

        composable<Screen.Analytics> {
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
                    navController.navigate(Screen.WorkoutUnified) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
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

        composable<Screen.AiExport> {
            AiExportScreen(onBack = { navController.popBackStack() })
        }


        composable<Screen.ExerciseLibrary> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ExerciseLibrary>()
            val isBatchAddMode = route.isSelectionMode
            var savedExerciseName by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                backStackEntry.savedStateHandle
                    .getStateFlow<String?>("saved_exercise_name", null)
                    .collectLatest { name ->
                        if (name != null) {
                            savedExerciseName = name
                            backStackEntry.savedStateHandle.remove<String>("saved_exercise_name")
                        }
                    }
            }
            val openExerciseEditor = exerciseEditorHandler { navController.navigate(it) }
            ExerciseLibraryScreen(
                isBatchAddMode = isBatchAddMode,
                savedExerciseName = savedExerciseName,
                onConsumeSavedExercise = { savedExerciseName = null },
                hasPendingSavedResult = { backStackEntry.savedStateHandle.contains("saved_exercise_name") },
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onBack = { navController.popBackStack() },
                onExerciseClick = { exerciseId ->
                    if (!route.isSelectionMode) {
                        openExerciseEditor(exerciseId)
                    }
                },
                onEditExerciseClick = openExerciseEditor,
                onBatchAdd = { selectedIds ->
                    if (route.isSelectionMode) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            "selected_exercises",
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
                            ?.set("saved_exercise_name", name)
                    }
                    navController.popBackStack()
                }
            )
        }
    }
}