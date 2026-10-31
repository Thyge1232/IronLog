package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.foundation.text.TextAutoSize
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorMeta
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledSelectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

// Fluebenet ejes af komponenten: kaldesteder må kun sende leadingIcon til ikoner, der ikke er et flueben.
private val ChipCheckIconSize = 18.dp

@Composable
internal fun IronLogFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    // Removable chip: false — gruppen er valgt per definition, og et tryk sletter.
    showSelectedCheck: Boolean = true,
    minHeight: Dp = ChipMinHeight,
    enabled: Boolean = true,
    colors: SelectableChipColors = ironLogChipColors()
) {
    val haptic = LocalHapticFeedback.current
    val resolvedLeading: (@Composable () -> Unit)? = leadingIcon ?: if (selected && showSelectedCheck) {
        {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(ChipCheckIconSize)
            )
        }
    } else null

    FilterChip(
        selected = selected,
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        label = {
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalTextStyle provides LocalTextStyle.current.copy(
                        fontWeight = if (selected) FontWeight(650) else FontWeight.Normal
                    )
                ) {
                    label()
                }
            }
        },
        modifier = modifier.heightIn(min = minHeight),
        enabled = enabled,
        leadingIcon = resolvedLeading,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(50),
        colors = colors,
        // #51: valgt chip beholder en kant. En deaktiveret valgt chip (fjern-chips under import)
        // beholder outline, så den ikke ser trykbar ud.
        border = BorderStroke(
            1.dp,
            if (selected && enabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
internal fun ironLogAssistChipColors(): ChipColors =
    AssistChipDefaults.assistChipColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        trailingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

@Composable
internal fun IronLogRemovableChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    enabled: Boolean = true
) {
    // A17: M3's SelectableChip sætter role=Checkbox og selected, men et tryk sletter.
    // Semantikken sættes derfor yderst: én knap der hedder det den gør.
    val removeAction = if (subLabel.isNullOrEmpty()) "Remove $label"
                       else "Remove $label, $subLabel"
    val semanticsModifier = if (enabled) {
        Modifier.clearAndSetSemantics {
            contentDescription = removeAction
            role = Role.Button
            // clearAndSetSemantics fjerner selectables klik; uden onClick annonceres
            // en knap uden handling (målt i uiautomator-dumpet).
            onClick(label = "Remove") { onRemove(); true }
        }
    } else {
        // Deaktiveret er chippen ren information — ingen rolle, intet at trykke på.
        Modifier.clearAndSetSemantics {
            contentDescription = if (subLabel.isNullOrEmpty()) label else "$label, $subLabel"
        }
    }

    IronLogFilterChip(
        selected = true,
        onClick = onRemove,
        enabled = enabled,
        // A#1/B#5: hele chippen er delete-target (se [ANTAGELSE BRUDT]).
        // A3: forrige kommentar lovede 48dp men pegede på ChipMinHeight = 40dp.
        // Tallet står nu i kaldet, så det ikke kan lyve igen.
        minHeight = SecondaryActionHeight,
        showSelectedCheck = false,
        modifier = modifier.then(semanticsModifier),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    // A7/A16: labelSmall bærer underordningen; farven arves og dæmpes med labelen.
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        // A15: krydset udgår når chippen ikke kan trykkes — ingen affordance uden handling.
        trailingIcon = if (enabled) {
            {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove $label",
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null
    )
}

@Composable
internal fun ironLogAssistChipOutlineColors(): ChipColors =
    AssistChipDefaults.assistChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = TextBlue,
        leadingIconContentColor = TextBlue,
        trailingIconContentColor = TextBlue
    )

/** Lige brede periodechips i én række; uden flueben, som klippede "12W" ved stor skrift. */
@Composable
internal fun <T> PeriodChips(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    val isLargeFont = LocalDensity.current.fontScale >= 1.3f
    if (isLargeFont) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                IronLogFilterChip(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    minHeight = SecondaryActionHeight,
                    showSelectedCheck = false,
                    label = {
                        Text(
                            text = label(item),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = IronLogAutoSizeFloorMeta,
                                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
                            )
                        )
                    }
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                IronLogFilterChip(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    minHeight = SecondaryActionHeight,
                    showSelectedCheck = false,
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text = label(item),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = IronLogAutoSizeFloorMeta,
                                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
                            )
                        )
                    }
                )
            }
        }
    }
}
