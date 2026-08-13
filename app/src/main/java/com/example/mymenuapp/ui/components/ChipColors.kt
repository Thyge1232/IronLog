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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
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
    trailingIcon: @Composable (() -> Unit)? = null,
    // A1: fluebenet er korrekt når `selected` er en TILSTAND man kan slå fra igen.
    // Det er det på Period, Language, Granularity og Include Metrics. Det er det
    // IKKE på den removable chip, hvor hele gruppen per definition er valgt og et
    // tryk sletter — dér er fluebenet appens eget "til"-signal sat på en knap der
    // gør det modsatte. Kaldsstedet afgør det, fordi komponenten ikke kan se
    // forskel: `selected = true` betyder begge dele.
    showSelectedCheck: Boolean = true,
    // A3: 38dp er fint for et fejltryk der bare vælger en anden periode. Det er
    // ikke fint for et target der sletter. Kaldsstedet kender konsekvensen.
    minHeight: Dp = ChipMinHeight,
    // A10: bruges når chippen skal kunne LÆSES men ikke ændres — Trend Exercises
    // vises deaktiveret frem for at forsvinde, når Strength Trend er fravalgt.
    enabled: Boolean = true
) {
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
        modifier = modifier.heightIn(min = minHeight),
        enabled = enabled,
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
    subLabel: String? = null,
    enabled: Boolean = true
) {
    IronLogFilterChip(
        selected = true,
        onClick = onRemove,
        enabled = enabled,
        // A#1/B#5: hele chippen er delete-target (se [ANTAGELSE BRUDT]).
        //
        // A3: kommentaren her lovede "48dp min-højde via eksisterende token" og
        // pegede på ChipMinHeight, som er 38dp. Den har været forkert siden den
        // blev skrevet, og den er grunden til at et destruktivt target på 38,2dp
        // (målt: 105px ved 2,75px/dp) overlevede flere runder — man læser
        // kommentaren og tjekker ikke tokenet. Nu står tallet i kaldet.
        minHeight = SecondaryActionHeight,
        showSelectedCheck = false,
        modifier = modifier,
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    // A7: var titleMedium (16sp) i onSurface — altså STØRRE og mere
                    // kontrastrig end det øvelsesnavn den kvalificerer (labelLarge,
                    // 14sp). Markøren råbte højere end sagen.
                    //
                    // Underordningen sker via størrelse alene, ikke via alpha:
                    // onPrimaryContainer ved alpha 0.7 måler 3,16:1 i lyst tema og
                    // falder dermed under 4,5:1. Fuld styrke måler 5,49:1 lyst og
                    // 8,10:1 mørkt. Farverollen er samtidig rettet fra onSurface,
                    // som ikke er den korrekte on-farve for en primaryContainer-flade.
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
