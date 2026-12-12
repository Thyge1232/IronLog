package com.example.mymenuapp.ui.screens.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.BellOff
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Shield
import com.example.mymenuapp.BuildConfig
import com.example.mymenuapp.data.health.HealthConnectAvailability
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.nav.NavigationRailMinWidthBreakpoint
import com.example.mymenuapp.nav.SingleColumnMaxWidth
import com.example.mymenuapp.nav.adaptiveMaxWidth
import com.example.mymenuapp.nav.rememberWindowWidthDp
import com.example.mymenuapp.services.WorkoutTimerService
import com.example.mymenuapp.ui.components.IronLogInfoDialog
import com.example.mymenuapp.ui.components.IronLogRestDurationMenu
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.IronLogSegmentedControl
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.backup.backupSummaryLabel
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.findActivity
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAiExport: () -> Unit,
    appVersion: String = BuildConfig.VERSION_NAME,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    // Pinned by goldens; reading the clock inside drifts the relative label.
    nowMillis: Long = viewModel.nowMillis()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var showHealthConnectDialog by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.markNotificationPermissionAsked()
        viewModel.updateTimerNotificationsEnabled(areTimerNotificationsEnabled(context))
    }

    LifecycleResumeEffect(Unit) {
        viewModel.updateTimerNotificationsEnabled(areTimerNotificationsEnabled(context))
        viewModel.refreshHealthConnectAvailability()
        onPauseOrDispose { }
    }

    val scrollState = rememberScrollState()
    val isWide = rememberWindowWidthDp() >= NavigationRailMinWidthBreakpoint

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            IronLogScreenHeader(
                title = "Settings",
                titleStyle = MaterialTheme.typography.headlineMedium,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .scrollAwareFadeEdgesVertical(
                    color = MaterialTheme.colorScheme.background,
                    canScrollUp = { scrollState.canScrollBackward },
                    canScrollDown = { scrollState.canScrollForward }
                )
                .verticalScroll(scrollState)
                .then(if (isWide) Modifier.adaptiveMaxWidth(SingleColumnMaxWidth) else Modifier)
                .padding(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = 8.dp,
                    bottom = 24.dp + LocalBottomBarPadding.current
                ),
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
                        IronLogSegmentedControl(
                            items = ThemeMode.entries,
                            selected = state.themeMode,
                            onSelect = viewModel::setThemeMode,
                            label = { it.label },
                            equalWidth = true,
                            minHeight = PrimaryActionHeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            SettingsSection("REST TIMER") {
                SettingsCard {
                    if (!state.areTimerNotificationsEnabled) {
                        RestNotificationsWarningRow(
                            onTurnOn = {
                                haptic.perform(TouchRole.TICK)
                                turnOnTimerNotifications(
                                    context = context,
                                    askedBefore = state.askedNotificationPermission,
                                    requestPermission = {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                )
                            }
                        )
                        HorizontalDivider(color = CardHairline)
                    }
                    var restMenuOpen by remember { mutableStateOf(false) }
                    IronLogSettingRow(
                        label = "Default rest",
                        subtitle = "Fallback when an exercise has no custom timer",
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
                            expanded = restMenuOpen,
                            onDismiss = { restMenuOpen = false },
                            onSelect = {
                                viewModel.setRestTimerSeconds(it)
                                restMenuOpen = false
                            }
                        )
                    }
                    HorizontalDivider(color = CardHairline)
                    SettingsSwitchRow(
                        label = "Beep when rest ends",
                        checked = state.isTimerBeepEnabled,
                        onCheckedChange = viewModel::setTimerBeepEnabled
                    )
                    HorizontalDivider(color = CardHairline)
                    SettingsSwitchRow(
                        label = "Lower music when rest ends",
                        checked = state.isTimerSoundEnabled,
                        onCheckedChange = viewModel::setTimerSoundEnabled
                    )
                    HorizontalDivider(color = CardHairline)
                    SettingsSwitchRow(
                        label = "Vibrate when rest ends",
                        checked = state.isTimerVibrateEnabled,
                        onCheckedChange = viewModel::setTimerVibrateEnabled
                    )
                }
            }

            SettingsSection("WORKOUT") {
                SettingsCard {
                    SettingsSwitchRow(
                        label = "Keep screen awake during workout",
                        subtitle = "Stays on during an active workout or rest timer",
                        checked = state.keepScreenAwakeDuringWorkout,
                        onCheckedChange = viewModel::setKeepScreenAwakeDuringWorkout
                    )
                    HorizontalDivider(color = CardHairline)
                    SettingsSwitchRow(
                        label = "25 kg plates",
                        subtitle = "Include 25 kg plates in barbell loading",
                        checked = state.plate25KgEnabled,
                        onCheckedChange = viewModel::setPlate25KgEnabled
                    )
                    HorizontalDivider(color = CardHairline)
                    SettingsSwitchRow(
                        label = "1.25 kg microplates",
                        subtitle = "Include 1.25 kg microplates in barbell loading",
                        checked = state.plate125KgEnabled,
                        onCheckedChange = viewModel::setPlate125KgEnabled
                    )
                    HorizontalDivider(color = CardHairline)
                    Column(
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 16.dp
                        )
                    ) {
                        Text(
                            text = "Post-Peak Straight Sets drop",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Reduces straight-set weights after a Peak block (skipped deloads drop once)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        IronLogSegmentedControl(
                            items = POST_PEAK_DROP_PCT_OPTIONS,
                            selected = state.postPeakStraightSetsDropPct,
                            onSelect = viewModel::setPostPeakStraightSetsDropPct,
                            label = ::formatPostPeakDropPctLabel,
                            equalWidth = true,
                            minHeight = PrimaryActionHeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            SettingsSection("DATA") {
                SettingsCard {
                    IronLogSettingRow(
                        label = "Backup & Restore",
                        subtitle = backupSummaryLabel(state.lastBackupAt, nowMillis),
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
                    HorizontalDivider(color = CardHairline)
                    IronLogSettingRow(
                        label = "Health Connect",
                        subtitle = healthConnectSubtitle(state.healthConnectAvailability),
                        titleStyle = MaterialTheme.typography.titleMedium,
                        subtitleStyle = MaterialTheme.typography.bodyMedium,
                        minHeight = 64.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            if (state.healthConnectAvailability == HealthConnectAvailability.UNAVAILABLE) {
                                showHealthConnectDialog = true
                            } else {
                                val intent = viewModel.buildHealthConnectPermissionsIntent()
                                    ?.takeIf { it.action != null }
                                    ?.apply {
                                        if (context.findActivity() == null) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                if (intent == null || runCatching { context.startActivity(intent) }.isFailure) {
                                    showHealthConnectDialog = true
                                }
                            }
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
                        subtitle = "Prompt for an AI chat",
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

            Text(
                text = settingsVersionLabel(appVersion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }

    if (showHealthConnectDialog) {
        IronLogInfoDialog(
            title = "Health Connect",
            body = "Health Connect is not available on this device. IronLog keeps all workout and bodyweight data 100% offline on your device.",
            icon = Lucide.Shield,
            onDismiss = { showHealthConnectDialog = false }
        )
    }
}

internal fun healthConnectSubtitle(availability: HealthConnectAvailability): String = when (availability) {
    HealthConnectAvailability.AVAILABLE_FRAMEWORK,
    HealthConnectAvailability.AVAILABLE_APK -> "On-device sync · 100% offline"
    HealthConnectAvailability.UNAVAILABLE -> "Unavailable on this device · 100% offline"
}

internal fun settingsVersionLabel(appVersion: String): String = "IronLog $appVersion"

internal fun areTimerNotificationsEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return false
    }
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    val nm = context.getSystemService(NotificationManager::class.java) ?: return true
    val restImportance = nm.getNotificationChannel(WorkoutTimerService.CHANNEL_ID)?.importance
    val doneImportance = nm.getNotificationChannel(WorkoutTimerService.DONE_CHANNEL_ID_V2)?.importance
    return restImportance != NotificationManager.IMPORTANCE_NONE &&
        doneImportance != NotificationManager.IMPORTANCE_NONE
}

internal fun notificationSettingsIntent(context: Context): Intent {
    val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val nm = context.getSystemService(NotificationManager::class.java)
    val blockedChannel = if (appEnabled && nm != null) {
        listOf(WorkoutTimerService.CHANNEL_ID, WorkoutTimerService.DONE_CHANNEL_ID_V2)
            .firstOrNull { id ->
                nm.getNotificationChannel(id)?.importance == NotificationManager.IMPORTANCE_NONE
            }
    } else null

    return if (blockedChannel != null) {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, blockedChannel)
        }
    } else {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    }

    if (showHealthConnectDialog) {
        IronLogInfoDialog(
            title = "Health Connect",
            body = "Health Connect is not available on this device. IronLog keeps all workout and bodyweight data 100% offline on your device.",
            icon = Lucide.Shield,
            onDismiss = { showHealthConnectDialog = false }
        )
    }
}

internal fun healthConnectSubtitle(availability: HealthConnectAvailability): String = when (availability) {
    HealthConnectAvailability.AVAILABLE_FRAMEWORK,
    HealthConnectAvailability.AVAILABLE_APK -> "On-device sync · 100% offline"
    HealthConnectAvailability.UNAVAILABLE -> "Unavailable on this device · 100% offline"
}

private fun turnOnTimerNotifications(
    context: Context,
    askedBefore: Boolean,
    requestPermission: () -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            val activity = context.findActivity()
            val showRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (!askedBefore || showRationale) {
                requestPermission()
                return
            }
        }
    }
    val intent = notificationSettingsIntent(context).apply {
        if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
private fun RestNotificationsWarningRow(
    onTurnOn: () -> Unit
) {
    val palette = signalPalette(SignalRole.WARNING)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.tint)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Lucide.BellOff,
            contentDescription = null,
            tint = palette.onTint,
            modifier = Modifier.size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Lock-screen timer notifications off",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight(650),
                color = palette.onTint
            )
            Text(
                text = "Countdown and next-set alerts won't appear when the screen is locked",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onTint
            )
        }
        IronLogTertiaryButton(
            text = "Turn on",
            onClick = onTurnOn,
            height = SecondaryActionHeight,
            shape = PillShape,
            border = BorderStroke(1.dp, palette.base),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.onTint),
            contentPadding = PaddingValues(horizontal = 12.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val haptic = LocalHapticFeedback.current
    IronLogSettingRow(
        label = label,
        subtitle = subtitle,
        titleStyle = MaterialTheme.typography.titleMedium,
        subtitleStyle = MaterialTheme.typography.bodyMedium,
        minHeight = 64.dp,
        modifier = Modifier
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = {
                    haptic.perform(TouchRole.TICK)
                    onCheckedChange(it)
                }
            )
            .padding(horizontal = 16.dp)
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else null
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
        shape = CardShape,
        color = CardContainer,
        border = if (dark) null else BorderStroke(1.dp, CardHairline)
    ) {
        Column(content = content)
    }
}

@Composable
private fun RestValuePicker(
    currentSeconds: Int,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${formatRestTime(currentSeconds)} ▾",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                softWrap = false
            )
        }
        IronLogRestDurationMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            selectedSeconds = currentSeconds,
            onSelect = onSelect
        )
    }
}

private val POST_PEAK_DROP_PCT_OPTIONS = listOf(0, 5, 10, 15)

private fun formatPostPeakDropPctLabel(pct: Int): String =
    if (pct == 0) "Off" else "−$pct%"

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }
