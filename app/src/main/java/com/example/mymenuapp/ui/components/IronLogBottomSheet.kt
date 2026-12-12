package com.example.mymenuapp.ui.components

import android.os.Build
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetGutter
import com.example.mymenuapp.ui.theme.SheetScrim
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.SheetShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@OptIn(ExperimentalMaterial3Api::class)
internal object IronLogModalDefaults {
    val confirmAllChanges: (SheetValue) -> Boolean = { true }

    @Composable
    fun rememberSheetState(
        skipPartiallyExpanded: Boolean = true,
        confirmValueChange: (SheetValue) -> Boolean = confirmAllChanges
    ): SheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded,
        confirmValueChange = confirmValueChange
    )
}

/** Fælles sheet-skal: header og sticky footer uden for det scrollbare indhold. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IronLogBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    confirmValueChange: (SheetValue) -> Boolean = IronLogModalDefaults.confirmAllChanges,
    sheetState: SheetState = IronLogModalDefaults.rememberSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmValueChange
    ),
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetContainer = SheetContainer
    ModalBottomSheet(
        onDismissRequest = {
            if (confirmValueChange(SheetValue.Hidden)) onDismissRequest()
        },
        modifier = modifier,
        sheetState = sheetState,
        properties = properties,
        shape = SheetShape,
        containerColor = sheetContainer,
        scrimColor = SheetScrim,
        dragHandle = { SheetDragHandle() },
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Top) }
    ) {
        // T-06: dialog-vinduets egen nav-bar-farve er systemgraa; faerg den som sheetet.
        val view = LocalView.current
        SideEffect {
            val window = ((view.parent as? DialogWindowProvider) ?: (view as? DialogWindowProvider))?.window
                ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.navigationBarColor = sheetContainer.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars =
                sheetContainer.luminance() > 0.5f
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (header != null) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = SheetGutter).padding(bottom = 12.dp)) {
                    header()
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = SheetGutter)
                    .then(if (footer == null) Modifier.padding(bottom = 16.dp) else Modifier)
            ) {
                content()
            }
            if (footer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .footerTopEdge()
                        .padding(horizontal = SheetGutter)
                        .padding(top = 12.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer
                )
            }
        }
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        )
    }
}

/** Sektionstitel + tonal flade; 16dp luft til næste sektion. */
@Composable
internal fun IronLogSheetSection(
    title: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SheetSectionShape,
            color = SheetSectionContainer,
            shadowElevation = CardShadowElevation
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

/** Ét udvalgsidiom til single- og multiselect; [role] sætter RadioButton eller Checkbox.
 *  Valgt flade = `secondaryContainer` + 1dp `SelectedOutline` (DESIGN.md §Grundregler 8). */
@Composable
internal fun IronLogSelectableRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    role: Role = Role.RadioButton,
    leading: (@Composable () -> Unit)? = null,
    showTrailingCheck: Boolean = true,
    title: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(SheetSectionShape)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(BorderStroke(1.dp, SelectedOutline), SheetSectionShape)
                } else {
                    Modifier
                }
            )
            .selectable(
                selected = selected,
                role = role,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(color = contentColor)) {
                title()
            }
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
        }
        if (showTrailingCheck) {
            Spacer(Modifier.width(8.dp))
            SelectableRowIndicator(selected = selected, role = role)
        }
    }
}

@Composable
private fun SelectableRowIndicator(selected: Boolean, role: Role) {
    val colors = MaterialTheme.colorScheme
    if (role == Role.Checkbox) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(InputShape)
                .then(
                    if (selected) Modifier.background(colors.primary)
                    else Modifier.border(2.dp, colors.outline, InputShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(2.dp, if (selected) colors.primary else colors.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        }
    }
}

/** Søgefelt: pill på surfaceContainerHighest uden kant; ryd-knap når feltet har tekst. */
@Composable
internal fun IronLogSheetSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    height: Dp = SecondaryActionHeight
) {
    val colors = MaterialTheme.colorScheme
    val fieldColor = colors.surfaceContainerHighest
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().height(height),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(PillShape)
                    .background(fieldColor)
                    .padding(start = 16.dp, end = if (value.isEmpty()) 16.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Lucide.Search,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = "Clear search",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}
