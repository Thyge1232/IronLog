package com.example.mymenuapp.nav

import android.annotation.SuppressLint
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IronLogScaffold(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isOnWorkoutGraph = currentDestination?.hierarchy?.any {
        it.hasRoute(Screen.WorkoutUnified::class)
    } == true

    val workoutEntry = remember(navBackStackEntry) {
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
    val onTimerSkip = remember(logViewModel) {
        { logViewModel?.timerManager?.skipTimer() ?: Unit }
    }
    val onFinishClick = remember(logViewModel) {
        { logViewModel?.openSurvey() ?: Unit }
    }
    val onTodayClick = remember(logViewModel) {
        { logViewModel?.requestScrollToToday() ?: Unit }
    }


    val showBottomBar by (logViewModel?.isBottomNavVisible ?: flowOf(true))
        .collectAsStateWithLifecycle(initialValue = true)

    val state by (logViewModel?.state ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)

    val timerState by (logViewModel?.timerManager?.timerState ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)

    val today by (logViewModel?.reactiveToday ?: kotlinx.coroutines.flow.flowOf(LocalDate.now()))
        .collectAsStateWithLifecycle(initialValue = LocalDate.now())

    val hasActiveWorkout = state?.let { st ->
        val page = st.pageCache[today]
        page != null && page.workout != null && page.exercises.isNotEmpty()
    } ?: false

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (logViewModel != null) {
                val periodization = state?.activeProgramPeriodization

                val topTitle = if (hasActiveWorkout || periodization == null) "WORKOUT" else periodization.programName
                val topSubtitle = if (hasActiveWorkout && periodization != null) {
                    "${periodization.programName} · ${periodization.blockType.displayName} (Wk ${periodization.weekInBlock})"
                } else if (!hasActiveWorkout && periodization != null) {
                    "${periodization.blockType.displayName} · Wk ${periodization.weekInBlock} · 🎯 RPE ${periodization.weekConfig.baseRpe}"
                } else null

                CompactIndustrialTopBar(
                    title = topTitle,
                    subtitle = topSubtitle,
                    actions = {
                        // Target Editor (Tune) - Altid synlig uanset workout-status
                        IconButton(
                            onClick = { logViewModel?.openTargetEditor() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Edit Targets",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (hasActiveWorkout) {
                            timerState?.let { ts ->
                                TimerChip(
                                    seconds = if (ts.isRunning) ts.secondsRemaining else -1,
                                    isRunning = ts.isRunning,
                                    onClick = {},
                                    onDurationSelected = onTimerDurationSelected,
                                    onSkip = onTimerSkip
                                )
                            }
                            TextButton(
                                onClick = onFinishClick,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("FINISH", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            }
                        } else {
                            // "Today" knappen bevares til hurtig navigation, når der ikke er en aktiv workout
                            IconButton(onClick = onTodayClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                )
            }
        },

        bottomBar = {
            if (showBottomBar) {
                val density = LocalDensity.current
                val indicatorHeightPx = with(density) { 3.dp.toPx() }

                val primaryColor = MaterialTheme.colorScheme.primary
                val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentDestination?.hierarchy?.any {
                            it.hasRoute(item.graphClass)
                        } == true

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    val isAtRoot = currentDestination?.hasRoute(item.rootDestination) == true
                                    if (!isAtRoot) {
                                        navController.popBackStack(item.rootDestination, inclusive = false)
                                    } else {
                                        logViewModel?.requestScrollToTop()
                                    }
                                } else {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Box {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    if (item == BottomNavDestination.Log && hasActiveWorkout && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-2).dp)
                                                .background(primaryColor, CircleShape)
                                        )
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent,
                                selectedIconColor = primaryColor,
                                selectedTextColor = primaryColor,
                                unselectedIconColor = unselectedColor,
                                unselectedTextColor = unselectedColor
                            ),
                            modifier = Modifier.drawBehind {
                                if (isSelected) {
                                    drawRect(
                                        color = primaryColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, indicatorHeightPx)
                                    )
                                }
                            }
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
    seconds: Int,
    isRunning: Boolean,
    onClick: () -> Unit,
    onDurationSelected: (Int) -> Unit,
    onSkip: () -> Unit
) {
    val displayText = if (seconds >= 0) {
        val mins = seconds / 60
        val secs = seconds % 60
        String.format("%02d:%02d", mins, secs)
    } else "--:--"

    var showMenu by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { showMenu = true },
            shape = RoundedCornerShape(16.dp),
            color = if (isRunning) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                    onClick = {
                        onDurationSelected(sec)
                        showMenu = false
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Skip timer", color = MaterialTheme.colorScheme.error) },
                onClick = {
                    onSkip()
                    showMenu = false
                }
            )
        }
    }
}