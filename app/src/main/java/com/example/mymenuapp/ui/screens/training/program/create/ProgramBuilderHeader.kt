package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight

@Composable
internal fun ProgramBuilderHeader(
    uiState: ProgramBuilderUiState,
    canUndo: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onNameChange: (String) -> Unit,
    onNameEditEnd: () -> Unit,
    onPeriodizationClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .padding(top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = SecondaryActionHeight),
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
            if (canUndo) {
                IconButton(onClick = onUndo, modifier = Modifier.size(SecondaryActionHeight)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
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
        PeriodizationChip(
            blockType = uiState.blockType,
            weekInBlock = uiState.weekInBlock,
            onClick = onPeriodizationClick
        )
    }
}

@Composable
private fun ProgramNameField(
    name: String,
    isCreate: Boolean,
    showError: Boolean,
    onNameChange: (String) -> Unit,
    onNameEditEnd: () -> Unit
) {
    val textStyle = if (isCreate) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.headlineLarge
    }
    val underline = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val fieldShape = remember {
        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCreate) {
                    Modifier
                        .height(PrimaryActionHeight)
                        .clip(fieldShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .drawBehind {
                            val stroke = 2.dp.toPx()
                            val y = size.height - stroke / 2f
                            drawLine(underline, Offset(0f, y), Offset(size.width, y), stroke)
                        }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = if (isCreate) 16.dp else 0.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = name,
            onValueChange = onNameChange,
            textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) onNameEditEnd() }
                .semantics {
                    contentDescription = if (name.isBlank()) "Program name" else "Program name: $name"
                },
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (name.isEmpty()) {
                        Text(
                            text = "Program Name",
                            style = textStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                .copy(alpha = PlaceholderAlpha)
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

@Composable
private fun PeriodizationChip(
    blockType: BlockType,
    weekInBlock: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = SecondaryActionHeight)
            .clip(PillShape)
            .clickable(onClickLabel = "Edit periodization", onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${blockType.stripCode} · week $weekInBlock/${blockType.maxWeeks}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
