package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ControlBorderStroke
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor

/** Fra denne skriftskala stables footerknapper lodret. */
internal const val StackedFooterFontScale = 1.5f

/** Gulvet for knaplabels følger ikke skriftskalaen, så autoSize har plads at krympe i. */
@Composable
internal fun buttonLabelMinFontSize(): TextUnit =
    ironLogScaleIndependentFloor(
        floorDp = MaterialTheme.typography.labelMedium.fontSize.value,
        max = MaterialTheme.typography.labelLarge.fontSize
    )

/** Den ene sekundære knapstil: primaryContainer-flade, TextBlue-skrift. */
@Composable
internal fun ironLogSecondaryButtonColors(contentColor: Color = TextBlue): ButtonColors =
    ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = contentColor
    )


// Tre knaptrin (DS-005 / UX-16 #144.2): alle tre trin deler standardhøjden 48 dp (SecondaryActionHeight),
// så Filled/Tonal/Outlined flugter i samme række; 56 dp (PrimaryActionHeight) reserveres til eksplicitte hero-CTA'er
// (fx FinishWorkoutBar) og IronLogExtendedFab.

/** Filled primary action; defaults to 48dp ([SecondaryActionHeight]), pass [PrimaryActionHeight] for hero CTAs. */
@Composable
internal fun IronLogPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = PillShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        content = content
    )
}

/** Owns the label; one line, shrinks rather than wraps. */
@Composable
internal fun IronLogPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = PillShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding
) {
    IronLogPrimaryButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        height = height,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        // One line, shrink not wrap: a fixed height clips the descenders of long labels.
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = buttonLabelMinFontSize(),
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}

/** Third tier for Cancel/Close; never route dismissals through the secondary tier. */
@Composable
internal fun IronLogTertiaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = PillShape,
    border: BorderStroke? = ControlBorderStroke,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        shape = shape,
        border = border,
        colors = colors,
        contentPadding = contentPadding,
        content = content
    )
}

/** Text overload: same label convention as the primary. */
@Composable
internal fun IronLogTertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = PillShape,
    border: BorderStroke? = ControlBorderStroke,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding
) {
    IronLogTertiaryButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        height = height,
        shape = shape,
        border = border,
        colors = colors,
        contentPadding = contentPadding
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = buttonLabelMinFontSize(),
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}

/** To-handlings footer til sheets; begge knapper deler bredden. */
@Composable
internal fun IronLogSheetFooter(
    primaryText: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    primaryEnabled: Boolean = true,
    secondaryEnabled: Boolean = true,
    primaryIcon: ImageVector? = null
) {
    val stacked = LocalDensity.current.fontScale >= StackedFooterFontScale
    val secondary: @Composable (Modifier) -> Unit = { m ->
        if (secondaryText != null && onSecondaryClick != null) {
            IronLogTertiaryButton(
                text = secondaryText,
                onClick = onSecondaryClick,
                enabled = secondaryEnabled,
                modifier = m
            )
        }
    }
    val primary: @Composable (Modifier) -> Unit = { m ->
        IronLogPrimaryButton(
            text = primaryText,
            onClick = onPrimaryClick,
            icon = primaryIcon,
            enabled = primaryEnabled,
            height = SecondaryActionHeight,
            modifier = m
        )
    }
    if (stacked) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            primary(Modifier.fillMaxWidth())
            secondary(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            secondary(Modifier.weight(1f))
            primary(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun IronLogSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    // primaryContainer, not surfaceContainerHigh: the neutral fill was 1.02:1 on light background (invisible).
    contentColor: Color = TextBlue,
    height: Dp = SecondaryActionHeight,
    shape: Shape = PillShape,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        shape = shape,
        colors = ironLogSecondaryButtonColors(contentColor),
        contentPadding = contentPadding
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        // labelLarge, not labelMedium: 12sp mono made action labels read as data tags.
        // One line, shrink not wrap: a fixed height clips the descenders of long labels.
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = buttonLabelMinFontSize(),
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}

/** Builds one semantics node: M3's FAB clears content semantics, so a label set inside never reaches TalkBack. */
@Composable
internal fun IronLogExtendedFab(
    expanded: Boolean,
    onClick: () -> Unit,
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val label = contentDescription
    ExtendedFloatingActionButton(
        text = text,
        icon = icon,
        onClick = onClick,
        expanded = expanded,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .heightIn(min = PrimaryActionHeight)
            .clearAndSetSemantics {
                this.contentDescription = label
                this.role = Role.Button
                this.onClick { onClick(); true }
            }
    )
}

@Composable
internal fun rememberCollapsingFabExpandedState(listState: LazyListState): State<Boolean> {
    return remember(listState) {
        derivedStateOf {
            !listState.isScrollInProgress || listState.firstVisibleItemIndex == 0
        }
    }
}
