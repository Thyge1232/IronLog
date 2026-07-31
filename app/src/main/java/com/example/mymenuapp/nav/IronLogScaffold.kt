package com.example.mymenuapp.nav

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.formatPeriodizationTag
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.theme.DataFontFamily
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

    val onTimerDurationSelected = remember(logViewModel) {
        { seconds: Int -> logViewModel?.startRestTimer(seconds) ?: Unit }
    }
    val onTimerAdd30 = remember(logViewModel) {
        { logViewModel?.timerManager?.addTime(30) ?: Unit }
    }
    val onTimerSkip = remember(logViewModel) {
        { logViewModel?.timerManager?.skipTimer() ?: Unit }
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
    var showTopBarMenu by remember { mutableStateOf(false) }
    var showEditConfirm by remember { mutableStateOf(false) }
    var showDeleteWorkoutConfirm by remember { mutableStateOf(false) }
    if (showEditConfirm) {
        AlertDialog(
            onDismissRequest = { showEditConfirm = false },
            title = { Text("Edit finished session?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You can correct weights, reps and RPE, and un-log or delete sets. Volume and PR history update immediately. Next-session targets are NOT recalculated."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    logViewModel?.setEditCompletedSession(true)
                    showEditConfirm = false
                }) { Text("EDIT", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditConfirm = false }) { Text("CANCEL") }
            }
        )
    }
    if (showDeleteWorkoutConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteWorkoutConfirm = false },
            title = { Text("Delete this workout?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will permanently delete all exercises and logged sets for this date. This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteWorkoutConfirm = false
                        logViewModel?.let { vm -> vm.deleteWorkout(vm.uiMetaFlow.value.currentPageDate) }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteWorkoutConfirm = false }) { Text("Cancel") }
            }
        )
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null) {
                val periodization = scaffoldState.activeProgramPeriodization

                val topTitle: String
                val topSubtitle: String?
                val editingTag = if (scaffoldState.isEditingCompletedSession) " · EDITING" else ""
                when {
                    periodization == null -> {
                        topTitle = "WORKOUT"
                        topSubtitle = if (scaffoldState.isEditingCompletedSession) "EDITING" else null
                    }
                    else -> {
                        topTitle = periodization.programName
                        topSubtitle =
                            formatPeriodizationTag(
                                periodization.blockType.displayName,
                                periodization.weekInBlock
                            ) + editingTag
                    }
                }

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
                                if (scaffoldState.isCurrentPageCompleted) {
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
                                if (scaffoldState.hasActiveWorkout) {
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
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text("Backup & Restore") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.SaveAlt,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showTopBarMenu = false
                                        navController.navigate(Screen.Backup)
                                    }
                                )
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
                        timerState = timerState,
                        onDurationSelected = onTimerDurationSelected,
                        onAdd30s = onTimerAdd30,
                        onSkip = onTimerSkip,
                        applyNavigationPadding = !showBottomBar
                    )
                }
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { destination ->
                            val isSelected =
                                currentDestination?.hierarchy?.any { it.hasRoute(destination.graphClass) } == true
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DataFontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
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


@Composable
private fun RestTimerBar(
    timerState: TimerState,
    onDurationSelected: (Int) -> Unit,
    onAdd30s: () -> Unit,
    onSkip: () -> Unit,
    applyNavigationPadding: Boolean
) {
    val seconds = timerState.secondsRemaining.coerceAtLeast(0)
    val displayText = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val infinite = rememberInfiniteTransition(label = "restPulse")
            val scale by infinite.animateFloat(
                initialValue = 1f, targetValue = 1.4f,
                animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
                label = "restPulseScale"
            )
            Box(
                Modifier.size(10.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "REST",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = displayText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Black
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.Timer,
                            contentDescription = "Change rest duration",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        listOf(60, 90, 120, 180).forEach { sec ->
                            DropdownMenuItem(
                                text = { Text("${sec}s") },
                                onClick = { onDurationSelected(sec); showMenu = false }
                            )
                        }
                    }
                }
                Surface(
                    onClick = onAdd30s,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier.height(36.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "+30s",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Surface(
                    onClick = onSkip,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "SKIP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Skip rest",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
