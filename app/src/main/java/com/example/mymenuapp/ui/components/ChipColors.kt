package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.SlateGray

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
    )



/**
 * UI2-#16: den valgte tilstand ejes af komponenten, ikke af kaldstedet.
 *
 * Chippen har altid haft en default på 18dp-fluebenet, men kaldstederne kunne
 * frit sende deres eget. På AI Coach Studio gjorde tre af fire kaldsteder netop
 * det, og de var ikke enige: Period-chippen fik 18dp og Normal vægt på den
 * valgte label, Language og Granularity fik 16dp og Bold. Samme komponent,
 * samme skærm, tre udseender — `4 weeks` stod tynd ved siden af et fedt
 * `Summary`.
 *
 * Vægten sættes nu via [LocalTextStyle] omkring label-slotten, så et kaldsted
 * ikke skal huske den. Bold vandt frem for Normal: den valgte chip er en
 * tilstand man skal kunne aflæse på afstand under genskin, og fed er den ene
 * kanal der virker uafhængigt af farve (S10).
 *
 * Sender et kaldsted alligevel sin egen [leadingIcon], respekteres den — det
 * bruges til ikoner der IKKE er et flueben (kalenderen på "Custom").
 */
private val ChipCheckIconSize = 18.dp

@Composable
internal fun IronLogFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val resolvedLeading: (@Composable () -> Unit)? = leadingIcon ?: if (selected) {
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
        onClick = onClick,
        label = {
            // #ID 8: Tvinger 100% vertikal midter-justering af tekst-labelen
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalTextStyle provides LocalTextStyle.current.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                ) {
                    label()
                }
            }
        },
        modifier = modifier.heightIn(min = ChipMinHeight),
        leadingIcon = resolvedLeading,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(50),
        colors = ironLogChipColors(),
        // The unselected chip's ONLY signifier. It had `outlineVariant`, which measures 1.12:1
        // against the light background and 1.19:1 against the dark surface — WCAG 1.4.11 asks
        // 3:1 of a boundary that carries meaning, and this one carries all of it: the label is
        // legible either way, so the border is the whole of "this is a control you can press".
        //
        // SlateGray works in both themes against both the surface a chip can sit on and the
        // background it can sit on: 4.83:1 / 4.08:1 in light, 3.60:1 / 3.96:1 in dark. One value,
        // not a per-theme pair, because the failure was symmetrical.
        border = if (selected) null else BorderStroke(1.dp, SlateGray)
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
    subLabel: String? = null
) {
    IronLogFilterChip(
        selected = true,
        onClick = onRemove,
        // A#1/B#5: hele chippen er delete-target (se [ANTAGELSE BRUDT]);
        // 48dp min-højde via eksisterende token.
        modifier = modifier.heightIn(min = ChipMinHeight),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label",
                modifier = Modifier.size(20.dp)
            )
        }
    )
}

@Composable
internal fun ironLogAssistChipOutlineColors(): ChipColors =
    AssistChipDefaults.assistChipColors(
        containerColor = Color.Transparent,
        labelColor = MaterialTheme.colorScheme.primary,
        leadingIconContentColor = MaterialTheme.colorScheme.primary,
        trailingIconContentColor = MaterialTheme.colorScheme.primary
    )
