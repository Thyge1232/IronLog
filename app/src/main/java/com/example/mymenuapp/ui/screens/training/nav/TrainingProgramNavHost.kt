package com.example.mymenuapp.ui.screens.training.nav


import androidx.compose.foundation.layout.padding

import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.mymenuapp.domain.MockDataInjector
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
        // LOG
        composable<Screen.WorkoutUnified> { backStackEntry ->
            val viewModel: WorkoutSessionViewModel = hiltViewModel()
            val savedStateHandle = backStackEntry.savedStateHandle

            LaunchedEffect(Unit) {
                savedStateHandle.getStateFlow("scroll_to_top_trigger", 0L)
                    .collectLatest { timestamp ->
                        if (timestamp > 0L) viewModel.requestScrollToTop()
                    }
            }

            WorkoutCalendarScreen(
                initialDate = LocalDate.now(),
                viewModel = viewModel,
                onNavigateToSwap = { plannedExerciseId ->
                    navController.currentBackStackEntry?.savedStateHandle?.set(
                        "swapping_planned_id",
                        plannedExerciseId
                    )
                    navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
                }
            )
        }

        // PROGRAMS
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
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry<Screen.ProgramList>()
            }
            val viewModel: ProgramBuilderViewModel = hiltViewModel(parentEntry)

            LaunchedEffect(route.programId) {
                if (route.programId != -1L) viewModel.loadProgram(route.programId)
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


        // ANALYTICS
        composable<Screen.Analytics> {
            AnalyticsScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.AiExport> {
            AiExportScreen(onBack = { navController.popBackStack() })
        }

        composable<Screen.More> {
            val mockViewModel = hiltViewModel<MockDataViewModel>()
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { paddingValues ->
                MoreScreen(
                    modifier = Modifier.padding(paddingValues),
                    onNavigateToLibrary = {
                        navController.navigate(Screen.ExerciseLibrary(isSelectionMode = false))
                    },
                    onNavigateToSettings = { navController.navigate(Screen.Settings) },
                    onNavigateToAiExport = { navController.navigate(Screen.AiExport(programId = -1L)) },
                    onInject6Weeks = {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    MockDataInjector.inject6WeeksOfData(mockViewModel.repository)
                                }
                                snackbarHostState.showSnackbar("✅ 6 weeks of mock data injected!")
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("❌ Error: ${e.message}")
                            }
                        }
                    },
                    onInject6Months = {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    MockDataInjector.inject6MonthsOfData(mockViewModel.repository)
                                }
                                snackbarHostState.showSnackbar("✅ 6 months of mock data injected!")
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("❌ Error: ${e.message}")
                            }
                        }
                    }
                )
            }
        }

        composable<Screen.ExerciseLibrary> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ExerciseLibrary>()
            ExerciseLibraryScreen(
                onBack = { navController.popBackStack() },
                onExerciseClick = { exerciseId ->
                    if (!route.isSelectionMode) {
                        navController.navigate(Screen.EditExercise(exerciseId = exerciseId))
                    }
                },
                onBatchAdd = { selectedIds ->
                    if (route.isSelectionMode) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            "selected_exercises",
                            selectedIds
                        )
                        navController.popBackStack()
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

        // HOME
        composable<Screen.Home> {
            HomeScreen(
                onStartWorkout = { _ -> navController.navigate(Screen.WorkoutUnified) },
                onNavigateToPrograms = { navController.navigate(Screen.ProgramList) },
                onNavigateToAnalytics = { navController.navigate(Screen.Analytics) },
                onNavigateToLibrary = {
                    navController.navigate(
                        Screen.ExerciseLibrary(
                            isSelectionMode = false
                        )
                    )
                }
            )
        }
    }
}
