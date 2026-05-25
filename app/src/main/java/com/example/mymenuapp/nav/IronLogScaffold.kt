package com.example.mymenuapp.nav

import android.annotation.SuppressLint
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Today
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
                val today = LocalDate.now()
                val periodization = state?.activeProgramPeriodization
                TopAppBar(
                    modifier = Modifier.height(50.dp),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column(
                            modifier = Modifier.padding(top = 4.dp, bottom = 0.dp)
                        ) {
                            if (hasActiveWorkout) {
                                Text(
                                    "WORKOUT",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 16.sp
                                )
                                if (periodization != null) {
                                    Text(
                                        text = "${periodization.programName} · ${periodization.blockType.displayName} (Wk ${periodization.weekInBlock})",
                                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                            } else {
                                Column(modifier = Modifier.padding(bottom = 0.dp)) {
                                    if (periodization != null) {
                                        Text(
                                            periodization.programName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 18.sp
                                        )
                                        Text(
                                            text = "${periodization.blockType.displayName} · Wk ${periodization.weekInBlock} · 🎯 RPE ${periodization.weekConfig.baseRpe}",
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text("WORKOUT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            // 3. Aligner knapperne vertikalt så de ikke svæver for højt
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            if (hasActiveWorkout) {
                                timerState?.let { ts ->
                                    TimerChip(
                                        seconds = if (ts.isRunning) ts.secondsRemaining else -1,
                                        isRunning = ts.isRunning,
                                        onClick = {},
                                        onDurationSelected = { seconds -> logViewModel.startRestTimer(seconds) },
                                        onSkip = { logViewModel.timerManager.skipTimer() }
                                    )
                                }
                                TextButton(
                                    onClick = { logViewModel.openSurvey() },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("FINISH", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                }
                            } else {
                                IconButton(onClick = { logViewModel.requestScrollToToday() }) {
                                    Icon(Icons.Default.Today, contentDescription = null)
                                }
                                IconButton(onClick = { /* Picker */ }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavItems.forEach { item ->
                            val isSelected = currentDestination?.hierarchy?.any {
                                it.hasRoute(item.graphClass)
                            } == true

                            NavigationBarItem(
                                selected = isSelected,
                                label = { Text(item.label) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                onClick = {
                                    if (isSelected) {
                                        val isAtRoot =
                                            currentDestination?.hasRoute(item.rootDestination) == true
                                        if (!isAtRoot) {
                                            navController.popBackStack(
                                                item.rootDestination,
                                                inclusive = false
                                            )
                                        } else {
                                            logViewModel?.requestScrollToTop()
                                        }
                                    } else {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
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