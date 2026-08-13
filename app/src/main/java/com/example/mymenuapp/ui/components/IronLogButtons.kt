// Ny fil: app/src/main/java/com/example/mymenuapp/ui/components/IronLogButtons.kt
package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import com.example.mymenuapp.ui.theme.NeutralActionContainer
import com.example.mymenuapp.ui.theme.NeutralActionContent
import java.util.Locale


/**
 * The filled, primary action — save, apply, continue, finish.
 *
 * This existed only as 16 separate `Button(` call sites, each deciding its own shape and height.
 * Half of them omitted `shape`, so half the app's primary buttons were Material's stadium pill
 * and the other half were the 8dp `shapes.medium` the rest of the design uses. One
 * (`CopyHistoryBottomSheet`) omitted the height too and rendered at Material's ~40dp default,
 * under the 48dp floor everything else here targets — on a control pressed with post-set hands.
 *
 * [height] is a parameter rather than a constant because 56dp is not always right: a primary
 * button paired with an [IronLogSecondaryButton] in a footer row has to match its 48dp, or the
 * two sit at different heights side by side. Pass [SecondaryActionHeight] there.
 *
 * A content slot rather than a `text: String` — call sites legitimately hold an icon, a spinner
 * while saving, or a label whose style differs. Constraining that would have pushed those back
 * out to raw `Button(` and rebuilt the problem.
 */
@Composable
internal fun IronLogPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = PrimaryActionHeight,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * The text overload: the component owns the label, not just the container.
 *
 * The slot variant standardised shape and height and left the label to the call sites, which
 * promptly invented three styles in one file — labelLarge Bold, titleMedium ExtraBold, and the
 * M3 default with ExtraBold and hand-rolled letterSpacing. Two primary buttons on two screens
 * were the same blue box with different type inside. This overload is the convention the caps
 * labels (DONE, ADVANCE, APPLY BLOCK) were already reaching for, made self-enforcing: uppercase,
 * labelLarge, Bold, 0.5sp tracking. The uppercasing lives here so a call site passing "Save All"
 * and one passing "SAVE ALL" render identically.
 *
 * `Locale.ENGLISH`, not the default: the labels are English strings, but a bare `uppercase()`
 * follows the PHONE's locale — on a Turkish device it maps `i` to `İ`, so "Finish" becomes
 * "FİNİSH". Centralising the label made this the app's busiest uppercase call, which is why it
 * is also the one that had to be pinned. See P21.
 *
 * Use the slot variant only when the content genuinely is not a text label — a spinner while
 * saving, or the AI-export grid's deliberately compact labelMedium pair.
 */
@Composable
internal fun IronLogPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = PrimaryActionHeight,
    shape: Shape = MaterialTheme.shapes.medium,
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
        // Never wrap, shrink instead. A button has a fixed height, so a label that wraps to a
        // second line does not make the button taller — it gets its descenders clipped, which
        // is what "APPLY STRATEGY" did on a weight(1f) half-width footer button. Reported from
        // the phone as the text being cut off at the bottom.
        //
        // The uppercase and the 0.5sp tracking this overload adds are what pushed that
        // particular label over the line, so the component that introduced the pressure is the
        // right place to absorb it — otherwise every caller has to know how wide its own label
        // renders. Same recipe as the bottom navigation's labels (IronLogScaffold), which hit
        // this first: one line, allowed to overflow visibly, auto-sized down to a floor.
        Text(
            text = text.uppercase(Locale.ENGLISH),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 11.sp,
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}

/**
 * The third tier: a plain outlined button, weaker than both of the above.
 *
 * This is what "Cancel", "Close" and "Keep existing" are, and it is NOT
 * [IronLogSecondaryButton]. That one carries a tonal `primaryContainer` fill and a `primary`
 * border — real emphasis, for a secondary ACTION. A dismiss sitting beside a filled primary has
 * to be quieter than it, so pushing these through the emphasised component would invert the
 * pair and make "Cancel" louder than "Save".
 *
 * The tier existed already; it just had no component. Eleven call sites wrote it out by hand and
 * four of them omitted `shape`, so a third of the app's cancel buttons were Material's stadium
 * pill beside the 8dp everything else uses — the same split P1 found in the filled button.
 *
 * [border] and [colors] stay open because three call sites legitimately differ: a destructive
 * "Clear Note" in `error`, a neutral `outlineVariant` cancel, and the ADVANCE button that is
 * outlined precisely so it does not compete with DONE.
 */
@Composable
internal fun IronLogTertiaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = MaterialTheme.shapes.medium,
    border: BorderStroke? = null,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = shape,
        border = border ?: ButtonDefaults.outlinedButtonBorder(enabled),
        colors = colors,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * MS-03: the primary owns its label so "Save All" and "SAVE ALL" render alike; the slot-only
 * tertiary had no such convention, so `Text("Cancel")` and `Text("CANCEL")` sat in two footers
 * and, in Configure Volume, beside an uppercased primary. Same recipe as the primary rather
 * than uppercasing inside the slot variant, which cannot see its own content.
 */
@Composable
internal fun IronLogTertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = SecondaryActionHeight,
    shape: Shape = MaterialTheme.shapes.medium,
    border: BorderStroke? = null,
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
            text = text.uppercase(Locale.ENGLISH),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 11.sp,
                maxFontSize = MaterialTheme.typography.labelLarge.fontSize
            )
        )
    }
}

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
        // labelLarge, not labelMedium: 12sp JetBrains Mono made these labels wear the same
        // font as the app's data tags (RPE values, chips), so a secondary ACTION read as a
        // tag. Actions now speak Inter like the primary tier; the case stays as passed so
        // the emphasis gap to the uppercase primary survives. The WCAG numbers above were
        // computed against the 4.5:1 small-text bar at 12sp — at 14sp Bold the bar drops
        // to 3:1 (large text), so the measured 6.27:1/10.89:1 gain headroom rather than
        // needing remeasurement.
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * BLD-03 / LST-01: the label in the `text` slot did not reach the accessibility tree. uiautomator
 * flagged this FAB `NAF="true"` on all three screens that use it — the only such node on the
 * program list — and a dump search for the literal string "Create Program" returned nothing. The
 * icon is decorative by design (`contentDescription = null`), so the button had no name at all.
 * On the builder that unnamed button is SAVE PROGRAM.
 *
 * `contentDescription` is therefore a required parameter, not an optional one: a call site that
 * forgets it is the bug this fixes, and the compiler is the only thing that reliably remembers.
 *
 * `clearAndSetSemantics` with the role and the click action re-declared by hand, because the two
 * obvious approaches were both measured on the device and both failed:
 *
 * 1. `Modifier.semantics(mergeDescendants = true)` out here produced a node carrying the name with
 *    `focusable="false"`, while the button's own node kept `clickable="true" focusable="true"` and
 *    an empty description. TalkBack stops on the focusable one, so the button was still nameless.
 *    Compose will not merge a descendant that is itself a merging node, and the FAB's clickable
 *    Surface is exactly that.
 * 2. Putting the description on a wrapper INSIDE the icon slot removed it from the tree entirely.
 *    M3's ExtendedFloatingActionButton clears the semantics of its own content — which is also why
 *    the label in the `text` slot never reached the tree in the first place, and therefore the
 *    whole reason this FAB had no name. Nothing placed inside it can be seen.
 *
 * So the node has to be built out here, as ONE node: cleared, named, `Role.Button`, and with
 * `onClick` re-declared so a screen reader's double-tap still activates it. Touch is unaffected —
 * `clearAndSetSemantics` changes what accessibility sees, not pointer input.
 *
 * Note what nearly hid all of this: uiautomator's `NAF="true"` flag cleared in BOTH failing
 * versions, including the one with no description anywhere. The acceptance criterion was written
 * as "no NAF" and would have passed on a button that announces nothing. Read the focusable node's
 * own description instead — that is what TalkBack reads.
 */
@Composable
internal fun IronLogNeutralExtendedFab(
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
        containerColor = NeutralActionContainer,
        contentColor = NeutralActionContent,
        modifier = Modifier
            .height(SecondaryActionHeight)
            .clearAndSetSemantics {
                this.contentDescription = label
                this.role = Role.Button
                this.onClick { onClick(); true }
            }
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
