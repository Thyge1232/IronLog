package com.example.mymenuapp.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.screens.training.log.MuscleTargetEditorSheet
import com.example.mymenuapp.ui.theme.ScreenPadding

/**
 * The one place that answers "what can I actually change?" (AC4).
 *
 * It **gathers** rather than moves: the barbell weight is still settable from a set row, the
 * rest length is still pickable from the timer bar, and the muscle targets still open from the
 * log's volume header. Each of those is the right place to change that thing *while training*.
 * What did not exist was a place to find them when not mid-session — and Backup & Restore, the
 * app's only global action, was living in a menu otherwise made of "this session" items.
 *
 * Two of these controls are new in the sense that nothing could reach them before: the rest
 * timer's default was never persisted at all (it reset to 3:00 on every app start), and the
 * timer's audio ducking was read by `WorkoutTimerService` from a preference nothing could
 * write. Neither is a new feature; both are the missing half of one.
 */
@Composable
fun SettingsScreen(
    onNavigateToBackup: () -> Unit,
    onNavigateToAiExport: () -> Unit,
    appVersion: String,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTargetEditor by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IndustrialSectionCard(title = "TRAINING") {
            IronLogSettingRow(
                icon = Icons.Default.FitnessCenter,
                label = "Barbell weight",
                subtitle = "Used when a set is logged against a bar"
            ) {
                ValuePicker(
                    current = state.barbellWeight,
                    options = BARBELL_OPTIONS,
                    label = { "%.1f kg".format(it) },
                    onSelect = viewModel::setBarbellWeight
                )
            }
            IronLogSettingRow(
                icon = Icons.Default.GpsFixed,
                label = "Weekly muscle targets",
                subtitle = targetsSubtitle(state),
                onClick = { showTargetEditor = true }
            ) { Chevron() }
        }

        IndustrialSectionCard(title = "REST TIMER") {
            IronLogSettingRow(
                icon = Icons.Default.Timer,
                label = "Default rest",
                subtitle = "What the timer starts at after a logged set"
            ) {
                ValuePicker(
                    current = state.restTimerSeconds.toDouble(),
                    options = REST_OPTIONS,
                    label = { formatRest(it.toInt()) },
                    onSelect = { viewModel.setRestTimerSeconds(it.toInt()) }
                )
            }
            IronLogSettingRow(
                icon = Icons.Default.VolumeUp,
                label = "Duck music when rest ends",
                subtitle = "Briefly lowers other audio instead of playing an alarm"
            ) {
                Switch(
                    checked = state.isTimerSoundEnabled,
                    onCheckedChange = viewModel::setTimerSoundEnabled
                )
            }
        }

        IndustrialSectionCard(title = "DATA") {
            IronLogSettingRow(
                icon = Icons.Default.SaveAlt,
                label = "Backup & Restore",
                subtitle = "Export every set to a JSON file you keep",
                onClick = onNavigateToBackup
            ) { Chevron() }
            IronLogSettingRow(
                icon = Icons.Default.Memory,
                label = "AI data export",
                subtitle = "Build a prompt about your training to paste elsewhere",
                onClick = onNavigateToAiExport
            ) { Chevron() }
        }

        IndustrialSectionCard(title = "ABOUT") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IronLog",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = appVersion,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showTargetEditor) {
        // The same sheet the log screen opens. It takes plain values rather than a ViewModel,
        // which is what makes it reusable here without either screen learning about the other.
        MuscleTargetEditorSheet(
            currentBaselines = state.targetBaselines,
            effectiveTargets = state.effectiveTargets,
            hiddenMuscles = state.hiddenMuscles,
            activeBlock = state.activeBlock,
            onDismiss = { showTargetEditor = false },
            onSaveTargets = { viewModel.saveTargets(it); showTargetEditor = false },
            onToggleVisibility = viewModel::toggleMuscleVisibility
        )
    }
}

/**
 * A compact "pick one of a few" control for the trailing slot: the current value, a caret, and
 * a menu.
 *
 * A chip row was the first attempt and does not fit — six rest lengths beside a label overflow
 * the row and force the label to two lines. This is the same shape the rest timer's bar uses
 * for its presets (LX32), which is also where the lifter meets this setting mid-session.
 */
@Composable
private fun ValuePicker(
    current: Double,
    options: List<Double>,
    label: (Double) -> String,
    onSelect: (Double) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label(current),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Change",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = { onSelect(option); expanded = false },
                    trailingIcon = {
                        // A menu has no fill to show selection with, so the current value is
                        // marked rather than merely listed.
                        if (option == current) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

/**
 * Says how many muscles the lifter has moved off the defaults, and how many are hidden — the two
 * facts that make the sheet worth opening. Counting saved rows rather than all groups matters:
 * a muscle with no row follows the default and changes when the default does.
 */
private fun targetsSubtitle(state: SettingsUiState): String {
    val customised = state.targetBaselines.size
    val hidden = state.hiddenMuscles.size
    val base = if (customised == 0) "All on defaults" else "$customised set by you"
    return if (hidden == 0) base else "$base · $hidden hidden"
}

private fun formatRest(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

private val BARBELL_OPTIONS = listOf(15.0, 20.0, 25.0)
private val REST_OPTIONS = listOf(60.0, 90.0, 120.0, 180.0, 240.0, 300.0)
