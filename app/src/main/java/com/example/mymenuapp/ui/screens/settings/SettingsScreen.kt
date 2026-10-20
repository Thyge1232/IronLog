package com.example.mymenuapp.ui.screens.settings

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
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

/** Det ene sted der svarer på "hvad kan jeg ændre?" (AC4). Fravalg: barbell weight, muscle targets (AC9). */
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
        // Tab-rod: ingen tilbagepil, der er intet at pop'e.
        CompactIndustrialTopBar(title = "Settings")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding)
                .padding(bottom = LocalBottomBarPadding.current),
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
                    // B2. Datoen for seneste backup er den eneste information skærmen giver, som løfteren ikke selv kan udlede.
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

            // S4: én statisk linje, derfor ingen kort. 16 dp vandret = kortenes indre polstring.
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


/** Kompakt "vælg én"-kontrol til trailing slot (LX32); [expanded] ejes af rækken (S3). */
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

/** Som [ValuePicker], over en enum; bevidst ikke generisk. */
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

/** Eksplicit `Locale.US` (regel 28). */
private fun formatRest(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

/** Dato frem for "3 days ago": en relativ frase læses som beroligelse. */
private fun formatLastBackup(epochMillis: Long?): String {
    if (epochMillis == null) return "Never"
    val date = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    return date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
}

private val REST_OPTIONS = listOf(60.0, 90.0, 120.0, 180.0, 240.0, 300.0)

