package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Undo2
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import kotlin.math.roundToInt

internal const val CompactEditContextBarTag = "program-builder-compact-edit-bar"

internal fun programStructureSummary(uiState: ProgramBuilderUiState): String? {
    val trainingDays = uiState.days.count { !it.isRestDay }
    if (trainingDays <= 0) return null
    val restInList = uiState.days.count { it.isRestDay }
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = trainingDays,
        restDaysInList = restInList,
        restDaysPerRotation = uiState.restDaysPerRotation
    ).coerceAtLeast(1)
    val weeklySessions = ((trainingDays * 7f) / rotationDays).roundToInt().coerceAtLeast(1)
    val sessionsLabel = if (weeklySessions == 1) "1 session/wk" else "$weeklySessions sessions/wk"
    val hasBlockSync = uiState.days.any { day ->
        day.exercises.any { it.progressionPreset == ProgressionPreset.BLOCK_DEFAULT }
    }
    val syncLabel = if (hasBlockSync) "Block-synced" else "Fixed scheme"
    return "$trainingDays-day split · Weekly target: $sessionsLabel · $syncLabel"
}

@Composable
internal fun CompactEditContextBar(
    dayName: String,
    exerciseName: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(CompactEditContextBarTag),
        color = MaterialTheme.colorScheme.background
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 4.dp, end = ScreenPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDone,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Lucide.ChevronLeft,
                        contentDescription = "Finish editing $exerciseName",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = listOfNotNull(
                        dayName.takeIf { it.isNotBlank() },
                        "Editing $exerciseName"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLarge)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
internal fun ProgramBuilderHeader(
    uiState: ProgramBuilderUiState,
    canUndo: Boolean,
    onBack: () -> Unit,
    onActivate: () -> Unit,
    onUndo: () -> Unit,
    onNameChange: (String) -> Unit,
    onNameEditEnd: () -> Unit,
    onNavigateToLog: () -> Unit = {}
) {
    val structureSummary = remember(
        uiState.days,
        uiState.restDaysPerRotation
    ) {
        programStructureSummary(uiState)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .padding(top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .offset(x = (-12).dp)
                    .heightIn(min = SecondaryActionHeight)
                    .clip(PillShape)
                    .clickable(onClickLabel = "Back to Programs", onClick = onBack)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Lucide.ChevronLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Programs",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            if (uiState.lastSavedText.isNotBlank()) {
                Text(
                    text = uiState.lastSavedText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // #76: eneste gem-feedback; TalkBack annoncerer ændring mellem "Saving…" og "Saved".
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            if (uiState.isEditMode && !uiState.originalIsActive) {
                TextButton(onClick = onActivate, modifier = Modifier.heightIn(min = SecondaryActionHeight)) {
                    Text("Make active", style = MaterialTheme.typography.labelLarge)
                }
            } else if (uiState.isEditMode && uiState.originalIsActive) {
                TextButton(
                    onClick = onNavigateToLog,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("Open Today", style = MaterialTheme.typography.labelLarge)
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (canUndo) {
                IconButton(onClick = onUndo, modifier = Modifier.size(SecondaryActionHeight)) {
                    Icon(
                        imageVector = Lucide.Undo2,
                        contentDescription = "Undo",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (!uiState.isEditMode) {
            Text(
                text = "NEW PROGRAM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ProgramNameField(
            name = uiState.programName,
            isCreate = !uiState.isEditMode,
            showError = uiState.programName.isBlank() && uiState.isDirty,
            onNameChange = onNameChange,
            onNameEditEnd = onNameEditEnd
        )
        if (structureSummary != null) {
            Text(
                text = structureSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun programNamePlaceholderColor(): Color =
    MaterialTheme.colorScheme.onSurface.copy(alpha = PlaceholderAlpha)

@Composable
private fun ProgramNameField(
    name: String,
    isCreate: Boolean,
    showError: Boolean,
    onNameChange: (String) -> Unit,
    onNameEditEnd: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val textStyle = if (isCreate) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.displaySmall
    }
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = when {
        showError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        isCreate -> MaterialTheme.colorScheme.outlineVariant
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isCreate) Modifier.heightIn(min = PrimaryActionHeight) else Modifier)
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (isCreate) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .border(1.dp, borderColor, MaterialTheme.shapes.medium)
            .padding(horizontal = if (isCreate) 16.dp else 0.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = name,
            onValueChange = { next ->
                onNameChange(next.replace("\n", "").replace("\r", ""))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    onNameEditEnd()
                }
            ),
            textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (!it.isFocused) onNameEditEnd()
                }
                .semantics {
                    contentDescription = if (name.isBlank()) "Program name" else "Program name: $name"
                },
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (name.isEmpty()) {
                        Text(
                            text = UNTITLED_PROGRAM_NAME,
                            style = textStyle,
                            color = programNamePlaceholderColor()
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
    if (showError) {
        Text(
            text = "Program name required",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
        )
    }
}
