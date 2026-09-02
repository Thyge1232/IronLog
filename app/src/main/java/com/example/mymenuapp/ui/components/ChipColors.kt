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
import com.example.mymenuapp.ui.theme.SlateGray
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        // A14: M3's defaults gav 2,31:1 lyst / 3,03:1 mørkt på onSurface@0,38. WCAG
        // undtager inaktive kontroller, men Trend Exercises-kortet blev netop bevaret
        // deaktiveret FOR at valgene kunne læses — undtagelsen gælder ikke et indhold
        // der er hele formålet. Målt her: 9,37:1 lyst, 5,96:1 mørkt.
        disabledSelectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

@Composable
internal fun ironLogSecondaryChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledSelectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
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
    // A1: fluebenet lyver på den removable chip — hele gruppen er valgt per
    // definition, og et tryk sletter i stedet for at slå fra.
    showSelectedCheck: Boolean = true,
    // A3: 38dp er nok til at vælge en periode, ikke til at slette.
    minHeight: Dp = ChipMinHeight,
    // A10: læsbar men ikke redigerbar, når Strength Trend er fravalgt.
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
        colors = colors,
        // The unselected chip's ONLY signifier. It had `outlineVariant`, which measures 1.12:1
        // against the light background and 1.19:1 against the dark surface — WCAG 1.4.11 asks
        // 3:1 of a boundary that carries meaning, and this one carries all of it: the label is
        // legible either way, so the border is the whole of "this is a control you can press".
        //
        // SlateGray works in both themes against both the surface a chip can sit on and the
        // background it can sit on: 4.83:1 / 4.08:1 in light, 3.60:1 / 3.96:1 in dark. One value,
        // not a per-theme pair, because the failure was symmetrical.
        //
        // A14: den deaktiverede chip får også kanten. Dens surfaceVariant-fyld står kun
        // 1,10:1 mod kortet, så fladen alene kan ikke bære 1.4.11's 3:1 — kanten måler
        // 4,39:1 mod fyldet og 4,83:1 mod kortet. Fyldet kan ikke bare gøres mørkere:
        // så holder det op med at se inaktivt ud.
        border = if (selected && enabled) null else BorderStroke(1.dp, SlateGray)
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
    // A17: TalkBack annoncerede chippen som "selected" mens et tryk sletter — det
    // stik modsatte af hvad den gør. Årsagen er ikke FilterChip: både den og
    // InputChip går gennem M3's private SelectableChip, som sætter
    // `role = Role.Checkbox` og videregiver `selected`. Et komponentskifte flytter
    // derfor ingenting, og det blev efterprøvet i frameworkets kilde frem for antaget.
    //
    // Semantikken sættes i stedet her, yderst i kæden, hvor den vinder over chippens
    // egen: én knap der hedder det den gør. `clearAndSetSemantics` frem for
    // `semantics` fordi det er selected-TILSTANDEN der skal væk, ikke suppleres.
    val removeAction = if (subLabel.isNullOrEmpty()) "Remove $label"
                       else "Remove $label, $subLabel"
    val semanticsModifier = if (enabled) {
        Modifier.clearAndSetSemantics {
            contentDescription = removeAction
            role = Role.Button
            // Skal erklæres her. clearAndSetSemantics fjerner også `selectable`s
            // klik-handling, og uden den annoncerer TalkBack en knap den ikke kan
            // aktivere — målt i uiautomator-dumpet, hvor noden kom ud med
            // clickable=false mens de øvrige chips havde en klikbar forfader.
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
        // A3: forrige kommentar lovede 48dp men pegede på ChipMinHeight = 38dp.
        // Tallet står nu i kaldet, så det ikke kan lyve igen.
        minHeight = SecondaryActionHeight,
        showSelectedCheck = false,
        modifier = modifier.then(semanticsModifier),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    // A7: var titleMedium (16sp) — større end navnet den kvalificerer.
                    // Størrelsen bærer underordningen; alpha 0.7 måler kun 3,16:1 i lyst.
                    // A16: farven arves fra LocalContentColor, så den dæmpes med labelen
                    // når chippen er deaktiveret. Låst gav 5,22:1 mod navnets 2,31:1.
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        // A15: krydset udgår når chippen ikke kan trykkes. Samme begrundelse som A10
        // brugte til at fjerne "Add exercise" frem for at gøre den grå — et
        // affordance-signal for en handling der ikke kan udføres. Det argument blev
        // ført i samme ID og nåede ikke hertil.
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
        containerColor = Color.Transparent,
        labelColor = MaterialTheme.colorScheme.primary,
        leadingIconContentColor = MaterialTheme.colorScheme.primary,
        trailingIconContentColor = MaterialTheme.colorScheme.primary
    )
