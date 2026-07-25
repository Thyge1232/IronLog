package com.example.mymenuapp.nav

import android.annotation.SuppressLint
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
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
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.theme.DataFontFamily
import kotlinx.coroutines.flow.StateFlow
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
    val builderNavFlow = remember(builderViewModel) {
        builderViewModel?.uiState?.map { it.expandedDayId != null } ?: flowOf(false)
    }
    val builderExpanded by builderNavFlow.collectAsStateWithLifecycle(initialValue = false)
    val isOnEditExercise = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.EditExercise::class)
    } == true
    val showBottomBar = when {
        isOnEditExercise -> false
        isOnBuilderGraph -> !builderExpanded
        else -> logNavVisible
    }
    var showTopBarMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null) {
                val periodization = scaffoldState.activeProgramPeriodization

                val topTitle: String
                val topSubtitle: String?
                when {
                    periodization == null -> {
                        topTitle = "WORKOUT"
                        topSubtitle = null
                    }

                    scaffoldState.hasActiveWorkout -> {
                        topTitle = periodization.programName
                        topSubtitle =
                            "${periodization.blockType.displayName} · Wk ${periodization.weekInBlock}"
                    }

                    else -> {
                        topTitle = periodization.programName
                        topSubtitle =
                            "${periodization.blockType.displayName} · Wk ${periodization.weekInBlock} · 🎯 RPE ${periodization.weekConfig.baseRpe}"
                    }
                }

                CompactIndustrialTopBar(
                    title = topTitle,
                    subtitle = topSubtitle,
                    actions = {
                        if (scaffoldState.hasActiveWorkout) {
                            TimerChip(
                                timerStateFlow = logViewModel.timerManager.timerState,
                                onDurationSelected = onTimerDurationSelected,
                                onAdd30s = onTimerAdd30,
                                onSkip = onTimerSkip
                            )
                            TextButton(
                                onClick = onFinishClick,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    "FINISH",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            IconButton(onClick = onTodayClick, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Default.Today,
                                    contentDescription = "Jump to today",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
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
                                onDismissRequest = { showTopBarMenu = false }) {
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
                                        showTopBarMenu = false; logViewModel.openTargetEditor()
                                    }
                                )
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
                                            logViewModel.deleteWorkout(logViewModel.uiMetaFlow.value.currentPageDate)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )

            }
        },

                bottomBar = {
                    if (showBottomBar) {
                        val primaryColor = MaterialTheme.colorScheme.primary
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
private fun TimerChip(
    timerStateFlow: StateFlow<TimerState>,
    onDurationSelected: (Int) -> Unit,
    onAdd30s: () -> Unit,
    onSkip: () -> Unit
) {
    val timerState by timerStateFlow.collectAsStateWithLifecycle()
    val seconds = if (timerState.isRunning) timerState.secondsRemaining else -1
    val isRunning = timerState.isRunning

    val displayText = if (seconds >= 0) {
        val mins = seconds / 60
        val secs = seconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    } else "--:--"

    var showMenu by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { showMenu = true },
            shape = RoundedCornerShape(16.dp),
            color = if (isRunning) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(end = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (isRunning) {
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "scale"
                    )
                    Box(
                        Modifier
                            .size(8.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                } else {

                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            listOf(60, 90, 120, 180).forEach { sec ->
                DropdownMenuItem(
                    text = { Text("${sec}s pause") },
                    onClick = { onDurationSelected(sec); showMenu = false }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("+30s") },
                leadingIcon = { Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp)) },
                enabled = isRunning,
                onClick = { onAdd30s(); showMenu = false }
            )
            DropdownMenuItem(
                text = { Text("Skip timer", color = MaterialTheme.colorScheme.error) },
                onClick = { onSkip(); showMenu = false }
            )

        }
    }
}