package com.example.mymenuapp.ui.screens.training.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.example.mymenuapp.ui.screens.home.HomeScreen
import com.example.mymenuapp.ui.screens.training.analytics.AiExportScreen
import com.example.mymenuapp.ui.screens.training.analytics.AnalyticsScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen
import com.example.mymenuapp.ui.screens.training.exercises.library.ExerciseLibraryScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutCalendarScreen
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import java.time.LocalDate

@Composable
fun TrainingProgramNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home,
        modifier = modifier
    ) {
        composable<Screen.Home> {
            HomeScreen(
                onStartWorkout = {
                    navController.navigate(Screen.WorkoutUnified(date = LocalDate.now().toString()))
                },
                onNavigateToPrograms = { navController.navigate(Screen.ProgramList) },
                onNavigateToAnalytics = { navController.navigate(Screen.Analytics) },
                onNavigateToLibrary = { navController.navigate(Screen.ExerciseLibrary) }
            )
        }

        composable<Screen.WorkoutUnified> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.WorkoutUnified>()
            val viewModel: WorkoutSessionViewModel = hiltViewModel()
            val savedStateHandle = backStackEntry.savedStateHandle
            val parsedDate = remember(route.date) { LocalDate.parse(route.date) }

            // Swap-håndtering
            val selectedExerciseId = savedStateHandle.get<Long>("selected_exercise_id")
            val swappingPlannedExerciseId = savedStateHandle.get<Long>("swapping_planned_id")
            LaunchedEffect(selectedExerciseId, swappingPlannedExerciseId) {
                if (selectedExerciseId != null && swappingPlannedExerciseId != null) {
                    viewModel.swapExercise(parsedDate, swappingPlannedExerciseId, selectedExerciseId)
                    savedStateHandle.remove<Long>("selected_exercise_id")
                    savedStateHandle.remove<Long>("swapping_planned_id")
                }
            }

            LaunchedEffect(route.dayId) {
                if (route.dayId != null && route.dayId != -1L) {
                    viewModel.createWorkoutFromTemplate(route.dayId, parsedDate)
                }
            }

            WorkoutCalendarScreen(
                initialDate = parsedDate,
                viewModel = viewModel,
                onNavigateToSwap = { plannedId ->
                    savedStateHandle["swapping_planned_id"] = plannedId
                    navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
                }
            )
        }

        composable<Screen.ProgramList> {
            TrainingProgramListScreen(
                onBack = { navController.popBackStack() },
                onProgramClick = { programId ->
                    navController.navigate(Screen.ProgramOverview(programId = programId))
                },
                onCreateNewProgram = {
                    navController.navigate(Screen.ProgramOverview(programId = -1L))
                }
            )
        }

        navigation<Screen.ProgramCreation>(startDestination = Screen.ProgramOverview()) {
            composable<Screen.ProgramOverview> { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.ProgramOverview>()
                val parentEntry = remember(backStackEntry) {
                    navController.getBackStackEntry<Screen.ProgramCreation>()
                }
                val sharedViewModel: ProgramBuilderViewModel = hiltViewModel(parentEntry)
                LaunchedEffect(route.programId) {
                    if (route.programId != -1L) sharedViewModel.loadProgram(route.programId)
                }
                ProgramBuilderScreen(
                    onBack = { navController.popBackStack() },
                    onActivateProgram = { _ ->
                        navController.popBackStack(Screen.ProgramList, inclusive = false)
                    },
                    navController = navController,
                    viewModel = sharedViewModel
                )
            }
        }

        composable<Screen.ExerciseLibrary> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ExerciseLibrary>()
            ExerciseLibraryScreen(
                onBack = { navController.popBackStack() },
                onExerciseClick = { exerciseId ->
                    if (route.isSelectionMode) {
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set("selected_exercise_id", exerciseId)
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.EditExercise(exerciseId = exerciseId))
                    }
                },
                onAddExerciseClick = { navController.navigate(Screen.EditExercise(exerciseId = -1L)) }
            )
        }

        composable<Screen.EditExercise> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.EditExercise>()
            EditExerciseScreen(
                exerciseId = route.exerciseId,
                onBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Analytics> {
            AnalyticsScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.AiExport> {
            AiExportScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.Settings> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Settings") }
        }
    }
}