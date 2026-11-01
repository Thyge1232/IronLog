package com.example.mymenuapp.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.screens.backup.backupAgeLabel
import com.example.mymenuapp.ui.screens.backup.backupDateLabel
import com.example.mymenuapp.ui.screens.backup.backupStatusLabel
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAiExport: () -> Unit,
    appVersion: String,
    // Pinned by goldens; static fallback when no clock is provided.
    nowMillis: Long = 0L,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxSize()) {
        IronLogRootHeader(
            title = "Settings",
            titleStyle = MaterialTheme.typography.headlineMedium,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(horizontal = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSection("APPEARANCE") {
                    SettingsCard {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 16.dp
                            )
                        ) {
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ThemeModeSelector(
                                current = state.themeMode,
                                onSelect = { viewModel.setThemeMode(it) },
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }

                SettingsSection("REST TIMER") {
                    SettingsCard {
                        var restMenuOpen by remember { mutableStateOf(false) }
                        IronLogSettingRow(
                            label = "Default rest",
                            subtitle = "Used when an exercise has no own rest",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            subtitleStyle = MaterialTheme.typography.bodyMedium,
                            minHeight = 64.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                restMenuOpen = true
                            }
                        ) {
                            RestValuePicker(
                                currentSeconds = state.restTimerSeconds,
                                options = REST_OPTIONS,
                                expanded = restMenuOpen,
                                onDismiss = { restMenuOpen = false },
                                onSelect = {
                                    viewModel.setRestTimerSeconds(it)
                                    restMenuOpen = false
                                }
                            )
                        }
                        HorizontalDivider(color = CardHairline)
                        IronLogSettingRow(
                            label = "Beep when rest ends",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            subtitleStyle = MaterialTheme.typography.bodyMedium,
                            minHeight = 64.dp,
                            modifier = Modifier
                                .toggleable(
                                    value = state.isTimerBeepEnabled,
                                    role = Role.Switch,
                                    onValueChange = {
                                        haptic.perform(TouchRole.TICK)
                                        viewModel.setTimerBeepEnabled(it)
                                    }
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Switch(
                                checked = state.isTimerBeepEnabled,
                                onCheckedChange = null,
                                thumbContent = if (state.isTimerBeepEnabled) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                        HorizontalDivider(color = CardHairline)
                        IronLogSettingRow(
                            label = "Duck music when rest ends",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            subtitleStyle = MaterialTheme.typography.bodyMedium,
                            minHeight = 64.dp,
                            modifier = Modifier
                                .toggleable(
                                    value = state.isTimerSoundEnabled,
                                    role = Role.Switch,
                                    onValueChange = {
                                        haptic.perform(TouchRole.TICK)
                                        viewModel.setTimerSoundEnabled(it)
                                    }
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Switch(
                                checked = state.isTimerSoundEnabled,
                                onCheckedChange = null,
                                thumbContent = if (state.isTimerSoundEnabled) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }

                SettingsSection("DATA") {
                    SettingsCard {
                        IronLogSettingRow(
                            label = "Backup & Restore",
                            subtitle = state.lastBackupAt?.let {
                                if (nowMillis > 0L) {
                                    "${backupAgeLabel(it, nowMillis)} · " +
                                        "${backupStatusLabel(it, nowMillis)}\n${backupDateLabel(it)}"
                                } else {
                                    backupDateLabel(it)
                                }
                            } ?: "No backup yet",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            subtitleStyle = MaterialTheme.typography.bodyMedium,
                            minHeight = 64.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onNavigateToBackup()
                            }
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                SettingsSection("AI COACH") {
                    SettingsCard {
                        IronLogSettingRow(
                            label = "AI Coach Studio",
                            subtitle = "Builds a prompt from your training data to paste into an AI chat",
                            titleStyle = MaterialTheme.typography.titleMedium,
                            subtitleStyle = MaterialTheme.typography.bodyMedium,
                            minHeight = 64.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onNavigateToAiExport()
                            }
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Box(Modifier.height(16.dp))
        }

        Text(
            text = "IronLog $appVersion · closed test",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 24.dp + LocalBottomBarPadding.current
                )
        )
    }
}

@Composable
private fun SettingsSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
        )
        content()
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(content = content)
    }
}

@Composable
private fun ThemeModeSelector(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            val selected = mode == current
            val shape = segmentShape(index, ThemeMode.entries.size)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .background(MaterialTheme.colorScheme.secondaryContainer, shape)
                                .border(1.dp, SelectedOutline, shape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
                        }
                    )
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onSelect(mode)
                        }
                    )
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

private fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val inner = IronLogCompactShape
    return RoundedCornerShape(
        topStart = if (index == 0) PillShape.topStart else inner.topStart,
        topEnd = if (index == count - 1) PillShape.topEnd else inner.topEnd,
        bottomEnd = if (index == count - 1) PillShape.bottomEnd else inner.bottomEnd,
        bottomStart = if (index == 0) PillShape.bottomStart else inner.bottomStart
    )
}

@Composable
private fun RestValuePicker(
    currentSeconds: Int,
    options: List<Int>,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = formatRestTime(currentSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = " · Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = formatRestTime(option),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelect(option)
                    },
                    trailingIcon = {
                        if (option == currentSeconds) {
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

// Standardhviletiden tilbyder også 5:00, så en gemt 300 s stadig kan vælges.
private val REST_OPTIONS = RestTimePresets + 300
