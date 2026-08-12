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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.theme.ScreenPadding

/**
 * The one place that answers "what can I actually change?" (AC4).
 *
 * Deliberately short. Two rows that were proposed for it were cut by the owner on the day it
 * was built, and both cuts were right:
 *
 *  - **Barbell weight** was a setting that did nothing. It threaded from DataStore through six
 *    files to `UnifiedSetRow`, which declared it as a parameter and never read it — the plate
 *    calculator it once fed was removed long ago. Gathering it here would have given a dead
 *    preference a prominent home. It is gone from the app entirely (AC9).
 *  - **Weekly muscle targets** belong to the log's volume header, where the numbers they govern
 *    are on screen. A target is edited while looking at how far through it you are.
 *
 * What is left is what has no better home: the rest timer's defaults, and the two data
 * exports. Backup in particular used to live in the log's overflow menu, beside "Edit Sets"
 * and "Delete Workout" — session actions — despite being the app's only global one.
 *
 * Both timer controls were unreachable before, not merely hard to find. The default rest
 * length was never persisted at all (it reset to 3:00 every process start, while the timer
 * bar's dropdown claimed to remember it), and the audio ducking was read by
 * `WorkoutTimerService` from a preference nothing could write. Neither is a new feature.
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

    Column(modifier = modifier.fillMaxSize()) {
        // Every other screen in the app announces itself with this bar; the first version of
        // this one started straight at a card, so the only thing naming the screen was the tab
        // label at the opposite end of the display. No back arrow: it is a tab root, and an
        // arrow here would offer to pop a back stack that has nothing on it.
        CompactIndustrialTopBar(title = "SETTINGS")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IndustrialSectionCard(title = "Appearance") {
                IronLogSettingRow(
                    icon = Icons.Default.DarkMode,
                    label = "Theme",
                    subtitle = "System follows the phone's own light and dark schedule"
                ) {
                    ThemePicker(current = state.themeMode, onSelect = viewModel::setThemeMode)
                }
            }

            IndustrialSectionCard(title = "Rest Timer") {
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

            IndustrialSectionCard(title = "Data") {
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

            IndustrialSectionCard(title = "About") {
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

/**
 * The same compact menu as [ValuePicker], over an enum instead of a number. Kept separate
 * rather than made generic: one shared function taking a label lambda and a list of `Any` would
 * be shorter to write and worse to read at both call sites.
 */
@Composable
private fun ThemePicker(current: ThemeMode, onSelect: (ThemeMode) -> Unit) {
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
                text = current.label,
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
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label) },
                    onClick = { onSelect(mode); expanded = false },
                    trailingIcon = {
                        if (mode == current) {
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

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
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


private fun formatRest(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

private val REST_OPTIONS = listOf(60.0, 90.0, 120.0, 180.0, 240.0, 300.0)
