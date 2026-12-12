package com.example.mymenuapp.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private const val DIALOG_MILLIS_PER_DAY = 86_400_000L

/** Fælles tekstinput-dialog (AP-20): auto-fokus, fuld markering, Save låst ved tom/uændret tekst. */
@Composable
internal fun IronLogTextInputDialog(
    title: String,
    initialValue: String,
    label: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "Save",
    dismissLabel: String = "Cancel",
    onDismissRequest: () -> Unit = onDismiss
) {
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val initialTrimmed = remember(initialValue) { initialValue.trim() }
    var fieldValue by remember(initialValue) {
        mutableStateOf(
            TextFieldValue(
                text = initialValue,
                selection = TextRange(0, initialValue.length)
            )
        )
    }
    val trimmed = fieldValue.text.trim()
    val canSave = trimmed.isNotEmpty() && trimmed != initialTrimmed
    val border = CardDefaultBorder
    val commit = {
        if (canSave) {
            haptic.perform(TouchRole.COMMIT)
            onConfirm(trimmed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(min = 280.dp, max = 560.dp)
            .then(if (border != null) Modifier.border(border, DialogShape) else Modifier),
        shape = DialogShape,
        containerColor = DialogContainer,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight(650),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            LaunchedEffect(Unit) {
                runCatching { focusRequester.requestFocus() }
            }
            IronLogTextField(
                value = fieldValue,
                onValueChange = { fieldValue = it },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            IronLogPrimaryButton(
                text = confirmLabel,
                onClick = commit,
                enabled = canSave,
                height = SecondaryActionHeight,
                shape = PillShape
            )
        },
        dismissButton = {
            IronLogTertiaryButton(
                text = dismissLabel,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                height = SecondaryActionHeight,
                shape = PillShape
            )
        }
    )
}

/** Fælles informationsdialog med valgfrit ikon-badge og valgfri indholds-slot (AP-20). */
@Composable
internal fun IronLogInfoDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    confirmLabel: String = "Got it",
    onDismissRequest: () -> Unit = onDismiss,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val border = CardDefaultBorder
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.then(if (border != null) Modifier.border(border, DialogShape) else Modifier),
        shape = DialogShape,
        containerColor = DialogContainer,
        icon = icon?.let {
            {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight(650),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        },
        confirmButton = {
            IronLogPrimaryButton(
                text = confirmLabel,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                height = SecondaryActionHeight,
                shape = PillShape
            )
        }
    )
}

/** Tekst-variant af informationsdialogen til korte forklaringer (AP-20). */
@Composable
internal fun IronLogInfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    confirmLabel: String = "Got it",
    onDismissRequest: () -> Unit = onDismiss
) {
    IronLogInfoDialog(
        title = title,
        onDismiss = onDismiss,
        modifier = modifier,
        icon = icon,
        confirmLabel = confirmLabel,
        onDismissRequest = onDismissRequest
    ) {
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Fælles datovælger-dialog i fast engelsk UTC-lokale og med Design-systemets DialogContainer/border. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IronLogDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "OK",
    dismissLabel: String = "Cancel",
    selectableDates: SelectableDates = DatePickerDefaults.AllDates
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val englishConfiguration = remember(configuration) {
        Configuration(configuration).apply { setLocale(Locale.ENGLISH) }
    }
    val englishContext = remember(context, englishConfiguration) {
        context.createConfigurationContext(englishConfiguration)
    }
    val haptic = LocalHapticFeedback.current
    val border = CardDefaultBorder

    CompositionLocalProvider(
        LocalConfiguration provides englishConfiguration,
        LocalContext provides englishContext
    ) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.toEpochDay() * DIALOG_MILLIS_PER_DAY,
            selectableDates = selectableDates
        )
        DatePickerDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                onDismiss()
            },
            modifier = modifier.then(if (border != null) Modifier.border(border, DialogShape) else Modifier),
            shape = DialogShape,
            colors = DatePickerDefaults.colors(containerColor = DialogContainer),
            confirmButton = {
                IronLogPrimaryButton(
                    text = confirmLabel,
                    onClick = {
                        val millis = state.selectedDateMillis
                        if (millis == null) {
                            haptic.perform(TouchRole.TICK)
                            onDismiss()
                        } else {
                            haptic.perform(TouchRole.COMMIT)
                            onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape
                )
            },
            dismissButton = {
                IronLogTertiaryButton(
                    text = dismissLabel,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape
                )
            }
        ) {
            // Re-provided inde i DialogWindow så titel og kalendergitter beholder Locale.ENGLISH.
            CompositionLocalProvider(
                LocalConfiguration provides englishConfiguration,
                LocalContext provides englishContext
            ) {
                DatePicker(
                    state = state,
                    colors = DatePickerDefaults.colors(containerColor = DialogContainer)
                )
            }
        }
    }
}

/** Tre-valgs dialog (primær, sekundær og tertiær afvisning) så ingen handling gemmes i dismiss (UX-026). */
@Composable
internal fun IronLogChoiceDialog(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    onDismissRequest: () -> Unit = onDismiss
) {
    val haptic = LocalHapticFeedback.current
    val border = CardDefaultBorder
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.then(if (border != null) Modifier.border(border, DialogShape) else Modifier),
        shape = DialogShape,
        containerColor = DialogContainer,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight(650),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogPrimaryButton(
                    text = primaryLabel,
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onPrimary()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
                IronLogSecondaryButton(
                    text = secondaryLabel,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSecondary()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
                IronLogTertiaryButton(
                    text = dismissLabel,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}
