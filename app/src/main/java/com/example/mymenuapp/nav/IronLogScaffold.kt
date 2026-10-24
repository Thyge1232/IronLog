package com.example.mymenuapp.nav

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.CompositionLocalProvider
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
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.HazeState
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.formatPeriodizationTag
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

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
        else -> true
    }


    val timerState by (logViewModel?.timerManager?.timerState ?: flowOf(TimerState()))
        .collectAsStateWithLifecycle(initialValue = TimerState())
    val timerBarVisible = logViewModel != null && timerState.isRunning
    LaunchedEffect(logViewModel?.timerManager) {
        logViewModel?.timerManager?.onTimerFinished?.collect {
            haptic.perform(TouchRole.ALERT)
        }
    }

    // LX22: Finish workout i bund-bar (finishBarVisible) og bevaret i top-menuen.
    val finishBarVisible = logViewModel != null && scaffoldState.hasActiveWorkout
    // P23: Dialoger overlever rotation (rememberSaveable), flygtige menuer gør ikke (remember).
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
            body = "You can correct weights, reps and RPE, and un-log or delete sets. Volume and PR history update immediately. Next-session targets are not recalculated.",
            confirmLabel = "Edit",
            icon = Lucide.Pencil,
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
            confirmLabel = "Delete",
            icon = Lucide.Trash2,
            onConfirm = {
                showDeleteWorkoutConfirm = false
                logViewModel?.let { vm -> vm.deleteWorkout(vm.uiMetaFlow.value.currentPageDate) }
            },
            onDismiss = { showDeleteWorkoutConfirm = false }
        )
    }
    val hazeState = remember { HazeState() }

    // Determine if we're on a root tab (Log, Programs, Library, Analytics)
    val isOnRootTab = currentDestination?.hierarchy?.any { it ->
        it.hasRoute(Screen.WorkoutUnified::class) ||
        it.hasRoute(Screen.ProgramList::class) ||
        it.hasRoute(Screen.ExerciseLibrary::class) ||
        it.hasRoute(Screen.Analytics::class)
    } == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null) {
                val periodization = scaffoldState.activeProgramPeriodization

                val topTitle: String
                val editingTag = if (scaffoldState.isEditingCompletedSession) " · Editing" else ""
                val blockLine = when {
                    periodization == null -> {
                        topTitle = "Workout"
                        if (scaffoldState.isEditingCompletedSession) "Editing" else null
                    }
                    else -> {
                        topTitle = periodization.programName
                        formatPeriodizationTag(
                            periodization.blockType.displayName,
                            periodization.weekInBlock
                        ) + editingTag
                    }
                }

                // LX3/LX26: Dagens programnavn, dagtype og "Today"-markør vises i topbaren.
                val dateLine = scaffoldState.currentPageDate?.let { _ ->
                    val todayPart = "Today".takeIf { scaffoldState.currentPageIsToday }
                    val dayTypePart = scaffoldState.currentPageDayType
                        ?.takeIf { type -> type.isNotBlank() }
                    listOfNotNull(todayPart, dayTypePart)
                        .takeIf { parts -> parts.isNotEmpty() }
                        ?.joinToString(" · ")
                }
                val topSubtitle = listOfNotNull(blockLine, dateLine)
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(" · ")

                CompactIndustrialTopBar(
                    title = topTitle,
                    subtitle = topSubtitle,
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
                            IronLogOverflowMenu(
                                expanded = showTopBarMenu,
                                onDismissRequest = { showTopBarMenu = false }
                            ) {
                                if (scaffoldState.hasActiveWorkout) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Finish workout",
                                                fontWeight = FontWeight.Bold,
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
                                            showTopBarMenu = false
                                            onFinishClick()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Edit targets") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.SlidersHorizontal,
                                            null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showTopBarMenu = false
                                        logViewModel.openTargetEditor()
                                    }
                                )
                                // R4/PSM-12: Edit sets vises når sessionen kan redigeres.
                                if (scaffoldState.canEditSets) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (scaffoldState.isEditingCompletedSession) "Done editing" else "Edit sets"
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                if (scaffoldState.isEditingCompletedSession) Lucide.Check else Lucide.Pencil,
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
                                // canDeleteWorkout kræver deliberate unlock via Edit sets for at undgå fejlsletning.
                                if (scaffoldState.canDeleteWorkout) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Delete workout",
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
                                            showTopBarMenu = false
                                            showDeleteWorkoutConfirm = true
                                        }
                                    )
                                }
                                // LX21: Backup & Restore findes i Settings under Data.
                            }
                        }
                    }

                )

            } else if (isOnRootTab) {
                // Root tabs (Programs, Library, Analytics) get a Settings gear icon in the top bar
                val title = when {
                    currentDestination?.hasRoute(Screen.ProgramList::class) == true || currentDestination?.hasRoute(Screen.ProgramOverview::class) == true -> "Program"
                    currentDestination?.hasRoute(Screen.ExerciseLibrary::class) == true || currentDestination?.hasRoute(Screen.EditExercise::class) == true -> "Exercises"
                    currentDestination?.hasRoute(Screen.Analytics::class) == true || currentDestination?.hasRoute(Screen.AiExport::class) == true -> "Progress"
                    else -> ""
                }
                CompactIndustrialTopBar(
                    title = title,
                    actions = {
                        IconButton(
                            onClick = { navController.navigate(Screen.Settings) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Lucide.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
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
                        modifier = Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeMaterials.ultraThick(MaterialTheme.colorScheme.surface)
                        ),
                        containerColor = Color.Transparent,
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
                                // AI Coach Studio åbnes fra Analytics-tandhjulet og skal lyse Analytics.
                                BottomNavDestination.Analytics -> currentDestination?.hierarchy?.any {
                                    it.hasRoute(Screen.Analytics::class) || it.hasRoute(Screen.AiExport::class)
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
                                        // P28: 24dp er M3's navigation standardstørrelse.
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        // Nav-label er én linje og skalerer automatisk ved høj font-skalering.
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
        // Log (aktiv træning: footers, numpad) beholder fuld bundpadding; øvrige skærme tegner under baren.
        val onLog = currentDestination?.hierarchy?.any { it.hasRoute(Screen.WorkoutUnified::class) } == true
        val navPadding = if (onLog) innerPadding else PaddingValues(top = innerPadding.calculateTopPadding())
        CompositionLocalProvider(
            LocalBottomBarPadding provides if (onLog) 0.dp else innerPadding.calculateBottomPadding()
        ) {
            TrainingProgramNavHost(
                navController = navController,
                modifier = Modifier.hazeSource(hazeState).padding(navPadding)
            )
        }
    }
}
