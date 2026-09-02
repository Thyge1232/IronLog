package com.example.mymenuapp.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.RowChevron
import java.util.Locale
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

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
    val haptic = LocalHapticFeedback.current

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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            IndustrialSectionCard(title = "Appearance") {
                var themeMenuOpen by remember { mutableStateOf(false) }
                IronLogSettingRow(
                    // S2: fulgte ikke tilstanden, så lyst tema viste en måne ved siden af
                    // ordet "Light". BrightnessAuto for SYSTEM frem for PhoneAndroid, der
                    // siger "telefon" og ikke "følg telefonen".
                    icon = when (state.themeMode) {
                        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Default.LightMode
                        ThemeMode.DARK -> Icons.Default.DarkMode
                    },
                    label = "Theme",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        themeMenuOpen = true
                    }
                ) {
                    ThemePicker(
                        current = state.themeMode,
                        expanded = themeMenuOpen,
                        onDismiss = { themeMenuOpen = false },
                        onSelect = { viewModel.setThemeMode(it); themeMenuOpen = false }
                    )
                }
            }

            IndustrialSectionCard(title = "Rest Timer") {
                var restMenuOpen by remember { mutableStateOf(false) }
                IronLogSettingRow(
                    icon = Icons.Default.Timer,
                    label = "Default rest",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        restMenuOpen = true
                    }
                ) {
                    ValuePicker(
                        current = state.restTimerSeconds.toDouble(),
                        options = REST_OPTIONS,
                        label = { formatRest(it.toInt()) },
                        expanded = restMenuOpen,
                        onDismiss = { restMenuOpen = false },
                        onSelect = { viewModel.setRestTimerSeconds(it.toInt()); restMenuOpen = false }
                    )
                }
                // S3: den ene række der IKKE er klikbar i hele bredden. Ejerens afgørelse:
                // en kontakt der kan rammes langt fra selve kontakten, kan slås om ved et
                // fejltryk midt i en session, og lyden opdages først når den mangler.
                IronLogSettingRow(
                    icon = Icons.Default.VolumeUp,
                    label = "Duck music when rest ends"
                ) {
                    Switch(
                        checked = state.isTimerSoundEnabled,
                        onCheckedChange = {
                            haptic.perform(TouchRole.TICK)
                            viewModel.setTimerSoundEnabled(it)
                        },
                        // S1: labelen er en søskende, ikke et barn, så kontakten havde intet
                        // navn. De to pickere løses af rækkeklikket; det kan denne ikke.
                        modifier = Modifier.semantics {
                            contentDescription = "Duck music when rest ends"
                        }
                    )
                }
                // Ikke klikbar i hele bredden, af samme grund som rækken ovenfor (S3).
                IronLogSettingRow(
                    icon = Icons.Default.NotificationsActive,
                    label = "Beep when rest ends"
                ) {
                    Switch(
                        checked = state.isTimerBeepEnabled,
                        onCheckedChange = {
                            haptic.perform(TouchRole.TICK)
                            viewModel.setTimerBeepEnabled(it)
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Beep when rest ends"
                        }
                    )
                }
            }

            IndustrialSectionCard(title = "Data") {
                IronLogSettingRow(
                    icon = Icons.Default.SaveAlt,
                    label = "Backup & Restore",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onNavigateToBackup()
                    }
                ) {
                    // B2. The one thing this screen says that the lifter cannot work out for
                    // themselves. There is no scheduled backup and no reminder, so before this
                    // line the only record that a backup had ever happened was whether they
                    // remembered taking one. On 2026-08-12 the entire training history came down
                    // to a manual export from nine minutes earlier.
                    Text(
                        text = formatLastBackup(state.lastBackupAt),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (state.lastBackupAt == null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    RowChevron(expanded = false)
                }
                IronLogSettingRow(
                    icon = Icons.Default.Memory,
                    label = "AI export",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onNavigateToAiExport()
                    }
                ) { RowChevron(expanded = false) }
            }

            // S4: var en håndrullet Row, så blev en række i et kort. Kortet gik 2026-08-21 på
            // ejerens valg — hårlinje, titel og 12 dp polstring om én statisk linje, og "About"
            // sagde ikke andet end rækken selv. 16 dp vandret, så ikonet står på samme
            // venstrekant som rækkerne inde i kortene: det er kortenes egen indre polstring.
            IronLogSettingRow(
                icon = Icons.Default.Info,
                label = "IronLog",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = appVersion,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
 *
 * S3: [expanded] er hejst op til rækken. Pickeren viser og forankrer menuen; den ejer ikke
 * længere klikket, fordi 76 % af rækkens bredde var død når den gjorde.
 */
@Composable
private fun ValuePicker(
    current: Double,
    options: List<Double>,
    label: (Double) -> String,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Double) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label(current),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                // Dekoration nu. "Change" var et navn fordi caret'en var kontrollen.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelect(option)
                    },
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
private fun ThemePicker(
    current: ThemeMode,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (ThemeMode) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = current.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label) },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelect(mode)
                    },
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

/**
 * `Locale.US` even here. `%d` on a value under an hour renders the same in Danish and English, so
 * this was latent rather than broken — but the bodyweight line in the AI export was the third time
 * an omitted locale reached a user in this repo, and "it happens to be safe today" is how the
 * previous two survived review. See CLAUDE.md rule 28.
 */
private fun formatRest(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

/**
 * When the last backup happened, as a date rather than "3 days ago".
 *
 * A relative phrase reads as reassurance — "recently" is what a lifter wants to hear and is not
 * what this row is for. A date makes them do the subtraction themselves, and that is the moment
 * the row is meant to create.
 */
private fun formatLastBackup(epochMillis: Long?): String {
    if (epochMillis == null) return "Never"
    val date = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    return date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
}

private val REST_OPTIONS = listOf(60.0, 90.0, 120.0, 180.0, 240.0, 300.0)

