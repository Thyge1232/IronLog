package com.example.mymenuapp.nav

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.mymenuapp.ui.screens.analytics.AiExportScreen
import com.example.mymenuapp.ui.screens.analytics.AnalyticsScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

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

            // Scroll-to-top trigger (uændret)
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow("scroll_to_top_trigger", 0L)
                    .collectLatest { timestamp ->
                        if (timestamp > 0L) viewModel.requestScrollToTop()
                    }
            }

            // Modtag resultat fra ExerciseLibrary — håndterer både add og swap
            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow<List<Long>?>("selected_exercises", null)
                    .collectLatest { ids ->
                        Log.d("SwapDebug", "selected_exercises received: $ids")
                        if (ids.isNullOrEmpty()) return@collectLatest
                        savedStateHandle.remove<List<Long>>("selected_exercises")
                        val swapId = savedStateHandle.get<Long>("swapping_planned_id")
                        Log.d("SwapDebug", "swapId=$swapId, routing to ${if (swapId != null && swapId != -1L) "confirmSwap" else "addExercises"}")
                        savedStateHandle.remove<Long>("swapping_planned_id")


                        if (swapId != null && swapId != -1L) {
                            // Swap-mode: erstat én øvelse, bevar sæt
                            viewModel.confirmSwapFromLibrary(
                                plannedExerciseId = swapId,
                                newTemplateId = ids.first(),
                                date = LocalDate.now()
                            )
                        } else {
                            // Add-mode: tilføj øvelser til workout
                            viewModel.addExercisesToWorkout(ids, LocalDate.now())
                        }
                    }
            }

            WorkoutCalendarScreen(
                initialDate = LocalDate.now(),
                viewModel = viewModel,
                onNavigateToSwap = { plannedExerciseId ->
                    Log.d("SwapDebug", "onNavigateToSwap called: plannedExerciseId=$plannedExerciseId")
                    backStackEntry.savedStateHandle.set("swapping_planned_id", plannedExerciseId)
                    navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
                }
            )
        }

        // ── PROGRAMS ─────────────────────────────────────────────────────────
        composable<Screen.ProgramList> {
            TrainingProgramListScreen(
                onBack = { navController.popBackStack() },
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
                viewModel = viewModel
            )
        }

        // ── ANALYTICS ────────────────────────────────────────────────────────
        composable<Screen.Analytics> {
            AnalyticsScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.AiExport> {
            AiExportScreen(onBack = { navController.popBackStack() })
        }

        // ── MORE ─────────────────────────────────────────────────────────────
        composable<Screen.More> {
            val snackbarHostState = remember { SnackbarHostState() }
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { paddingValues ->
                MoreScreen(
                    modifier = Modifier.padding(paddingValues),
                    onNavigateToLibrary = {
                        navController.navigate(Screen.ExerciseLibrary(isSelectionMode = false))
                    },
                    onNavigateToSettings = { navController.navigate(Screen.Settings) },
                    onNavigateToAiExport = { navController.navigate(Screen.AiExport(programId = -1L)) },
                )
            }
        }

        // ── EXERCISE LIBRARY ─────────────────────────────────────────────────
        composable<Screen.ExerciseLibrary> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ExerciseLibrary>()
            ExerciseLibraryScreen(
                isSwapMode = route.isSelectionMode,
                onBack = { navController.popBackStack() },
                onExerciseClick = { exerciseId ->
                    if (!route.isSelectionMode) {
                        navController.navigate(Screen.EditExercise(exerciseId = exerciseId))
                    }
                },
                onBatchAdd = { selectedIds ->
                    Log.d("SwapDebug", "onBatchAdd called: $selectedIds, isSelectionMode=${route.isSelectionMode}")
                    if (route.isSelectionMode) {
                        navController.previousBackStackEntry?.savedStateHandle?.set("selected_exercises", selectedIds)
                        Log.d("SwapDebug", "set selected_exercises on previousBackStackEntry")
                        navController.popBackStack()
                    }

                },
                onAddExerciseClick = {
                    navController.navigate(Screen.EditExercise(exerciseId = -1L))
                }
            )
        }

        // ── EDIT EXERCISE ─────────────────────────────────────────────────────
        composable<Screen.EditExercise> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.EditExercise>()
            EditExerciseScreen(
                exerciseId = route.exerciseId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}