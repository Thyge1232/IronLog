// Ny fil: app/src/main/java/com/example/mymenuapp/ui/components/IronLogButtons.kt
package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import com.example.mymenuapp.ui.theme.NeutralActionContainer
import com.example.mymenuapp.ui.theme.NeutralActionContent


@Composable
internal fun IronLogSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    // P-03: additive farveparametre, så kaldsteder med en tonal rækkeflade kan
    // hæve kontrasten. Parametrene bliver — kun defaults'ene er målt om.
    //
    // UI2-#15: begge defaults fejlede WCAG, og i BEGGE temaer. Målt før:
    //
    //   | | kant vs surface | label vs container |
    //   | LIGHT | 1,63:1 | 4,84:1 |
    //   | DARK  | 1,70:1 | 4,21:1 |
    //
    // Kravet er 3:1 for kanten (non-text, 1.4.11) og 4,5:1 for labelen —
    // labelMedium er 12sp, altså under grænsen for "stor tekst", så fed skrift
    // giver ingen lempelse. Auditen kaldte det et dark-mode-problem; light var
    // faktisk den værste af de to på kanten.
    //
    // `primary` kan ikke nå 4,5:1 som lille tekst på nogen mørk flade tæt på
    // surface — #3B82F6 topper på 4,55:1 mod ren sort. Labelen skal derfor bruge
    // `onPrimaryContainer`, som er det token fladen allerede er tonet med.
    // Efter: kant 3,10:1 / 3,11:1, label 6,27:1 / 10,89:1.
    //
    // Emfase-varianten (fuld primary-kant) er stadig tydeligt stærkere end
    // defaulten — 5,17:1 mod 3,10:1 i light, 4,73:1 mod 3,11:1 i dark — så
    // "Activate" skiller sig stadig ud fra en almindelig sekundærknap.
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(SecondaryActionHeight),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            contentColor = contentColor
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun IronLogNeutralExtendedFab(
    expanded: Boolean,
    onClick: () -> Unit,
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    ExtendedFloatingActionButton(
        text = text,
        icon = icon,
        onClick = onClick,
        expanded = expanded,
        containerColor = NeutralActionContainer,
        contentColor = NeutralActionContent,
        modifier = Modifier
            .height(SecondaryActionHeight)
            .then(modifier)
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
