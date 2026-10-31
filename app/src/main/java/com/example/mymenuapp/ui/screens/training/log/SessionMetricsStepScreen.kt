package com.example.mymenuapp.ui.screens.training.log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform

/**
 * Eget trin mellem "Finish" og opsummeringen. Alt er valgfrit: "Skip" (og tilbage) går videre
 * uden at gemme; passet er allerede gemt, så trinnet kun skriver målingerne.
 */
@Composable
internal fun SessionMetricsStepScreen(
    initial: SurveyAnswers,
    saveState: SurveySaveState,
    onSave: (Int?, Int?, Float?, Double?) -> Unit,
    onSkip: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var sleep by rememberSaveable { mutableStateOf(initial.sleep) }
    var stress by rememberSaveable { mutableStateOf(initial.stress) }
    var rpe by rememberSaveable { mutableStateOf(initial.rpe) }
    var bodyweight by rememberSaveable { mutableStateOf(initial.bodyweight) }
    val isSaving = saveState == SurveySaveState.SAVING
    val hasAnySelection = sleep != null || stress != null || rpe != null || bodyweight.isNotBlank()

    BackHandler(enabled = !isSaving) { onSkip() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = ScreenPadding)
                        .padding(top = 8.dp, bottom = 24.dp)
                ) {
                    if (saveState == SurveySaveState.FAILED) {
                        Text(
                            text = "Couldn't save. Your answers are kept — try again or skip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    IronLogPrimaryButton(
                        text = "Save and continue",
                        enabled = hasAnySelection && !isSaving,
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            onSave(sleep, stress, rpe, bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 })
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight,
                        shape = PillShape
                    )
                    Spacer(Modifier.height(8.dp))
                    IronLogTertiaryButton(
                        text = "Skip",
                        enabled = !isSaving,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onSkip()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 16.dp)
        ) {
            Text(
                text = "Session metrics",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Optional. Your workout is already saved.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            SurveyFields(
                sleep = sleep,
                onSleep = { sleep = it },
                stress = stress,
                onStress = { stress = it },
                rpe = rpe,
                onRpe = { rpe = it },
                bodyweight = bodyweight,
                onBodyweight = { bodyweight = it },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
