package com.example.mymenuapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.AccentBarWidth
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.SlateGray
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

// ─── EMPHASIS MODEL ─────────────────────────────────────────────────────────
enum class RowEmphasis { Normal, Selected, Focused, Dragging }
internal fun Modifier.nestedTreeLine(
    indent: Dp = 16.dp,
    lineColor: Color
): Modifier = this
    .padding(start = indent)
    .drawWithContent {
        drawContent()
        drawLine(
            color = lineColor,
            start = Offset(indent.toPx() * 0.5f, 0f),
            end = Offset(indent.toPx() * 0.5f, size.height),
            strokeWidth = 1.dp.toPx()
        )
    }
private val DragZoneFraction = 0.33f

@Composable
private fun BoxScope.RowDragZone(handle: Modifier) {
    Box(Modifier.matchParentSize()) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(DragZoneFraction)
                .align(Alignment.CenterStart)
                .then(handle)
        )
    }
}

// ─── MENU SCRIM ─────────────────────────────────────────────────────────────
// Flyttet hertil fra TrainingProgramListScreen 2026-08-13 (BLD-07). Builderens dagmenu har
// nøjagtig samme problem som programlistens rækkemenu havde, og en kopi nummer to af denne
// begrundelse ville være en begrundelse der kan komme til at modsige sig selv. Teksten nedenfor
// er uændret fra FIX-P02-A; kun `private` er blevet `internal`.
// FIX-P02-A: dropdown-fladen tegnes oven på indholdet under sit anker og
// efterlader fragmenter — halve Activate-knapper, eller en 11,3dp stribe af
// "+ Create Program" — der stadig aflæses som selvstændige kontroller.
//
// Kravet er PERCEPTUELT, ikke geometrisk (handoffets "Ønsket tilstand"):
// overlappet må gerne bestå, hvis det overlappede indhold entydigt er trådt
// tilbage til grund. Skadesmodellen er figur/grund — en halv kontrol er støj
// fordi øjet forsøger at lukke den (Gestalt closure) og fejler; et fragment på
// grund forsøger øjet ikke at lukke. En geometrisk løsning er desuden ikke
// mulig inden for DropdownMenu: Activate-knapperne fylder x 578–889 px, og
// enhver brugbar menubredde skærer den kolonne — kun en menu under 69dp ville
// undgå det, altså et komponentskifte for et polish-ID.
//
// Sort, og EKSPLICIT sort frem for `colorScheme.scrim`: den rolle er ikke sat i
// denne app, så den ville falde tilbage på M3's baseline. Baseline er ren sort
// i dag og dermed harmløs, men at bygge på en usat rolle er præcis det mønster
// P-14 dokumenterer som fejlkilde.
internal val MenuScrimColor = Color.Black

// Reviewers målinger, fragment mod UMIDDELBAR OMGIVELSE, i begge temaer. Det
// bindende element er Activate-knappens kant mod sin rækkeflade i light — det
// dårligst dæmpede fragment i hele opsætningen, ikke FAB'en:
//
//   alpha 0,40 → 3,12 light kant/række           FEJLER AC1's 3:1-grænse
//   alpha 0,45 → 2,90 light kant/række           (det reelle gulv)
//   alpha 0,50 → 2,64 light kant/række · 2,54 FAB/bg · 2,00 dark kant/række
//
// 0,50 er valgt med 0,45 som gulv; sænk den ikke. Der er også et loft: AC2
// fastslår at fragmentets INTERNE læsbarhed IKKE er et kriterium ("Acti" må
// gerne stadig kunne læses inde i fragmentet). At slukke den ville kræve alpha
// ≥0,55–0,60 og give en rækkemenu modal vægt — selvstændigt et Von
// Restorff-brud.
internal const val MenuScrimAlpha = 0.50f

// BLD-10: dæmpningen løser fragmenterne, ikke menuens EGEN kant mod grunden — i mørkt tema
// har en sort scrim på næsten sorte rækker ikke luminans nok at tage af. Den halvdel er
// `MenuBorder` i Theme.kt.

/**
 * FIX-P02-A: dæmpningen er en REN draw-modifier, aldrig en wrapper-composable
 * eller en padding. `drawWithContent` tilføjer ingen layout-node og kan derfor
 * ikke flytte den intrinsiske måling — FIX-P01-A's kæde
 * `height(IntrinsicSize.Min)` + `heightIn(min = ProgramRowMinHeight)` +
 * `fillMaxHeight()` på ⋮-ankeret er verificeret til 0,00–0,18dp afvigelse og må
 * ikke rykke sig. Alt der tilføjer et layout-niveau kan gøre præcis det.
 *
 * Dæmpningen lægges PR. ELEMENT, ikke som fuldskærms-overlay. To grunde:
 * ophavsrækken skal blive udækket OG udæmpet (P-01.2 / AC3) — dæmpningen må
 * ikke røre den, for den er dens markering; og de tomme områder mellem
 * elementer skal blive udæmpede, så scrimmens egen kant aldrig falder midt i et
 * element og ikke skaber synlig banding i tomrum (AC4).
 *
 * `shape` findes fordi FAB'en er afrundet: vores draw-modifier ligger uden for
 * komponentens egen clip, så en `drawRect` ville lægge sorte hjørnefirkanter
 * uden for dens flade.
 */
internal fun Modifier.menuScrim(
    dimmed: Boolean,
    shape: Shape = RectangleShape
): Modifier = if (!dimmed) {
    this
} else {
    this.drawWithContent {
        drawContent()
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = MenuScrimColor,
            alpha = MenuScrimAlpha
        )
    }
}


val LocalRowEmphasis = staticCompositionLocalOf { RowEmphasis.Normal }

@Composable
private fun titleColorFor(emphasis: RowEmphasis): Color = when (emphasis) {
    RowEmphasis.Selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurface          // log-kort navn rettes herfra i M5
}

@Composable
private fun subColorFor(emphasis: RowEmphasis): Color = when (emphasis) {
    // #1 (SSOT v7.8): a selected row's subtitle carries FULL onPrimaryContainer, never a
    // 0.7-diluted tint. The dilution was the weakest-contrast text on the exact state the
    // lifter confirms at a glance, and it washes out under gym glare. Now matches K18
    // (selected chip label = full onPrimaryContainer). No new channel is added — K23
    // accent-bar stays at its two legal homes; selection keeps its existing fill +
    // (check / border-absence) channels (S10 already satisfied).
    RowEmphasis.Selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IronLogRow(
    modifier: Modifier = Modifier,
    emphasis: RowEmphasis = RowEmphasis.Normal,
    accentBar: Boolean = false,
    showDivider: Boolean = true,
    horizontalPadding: Dp = ScreenPadding,
    startPadding: Dp = horizontalPadding,
    endPadding: Dp = horizontalPadding,
    minHeight: Dp = SecondaryActionHeight,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    dragHandleModifier: Modifier? = null,
    leading: @Composable (RowScope.() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    // Remembered: drawWithContent-lambdaen genbruges når accentBar/farve er uændret (ingen per-recomposition alloc)
    val accentModifier = remember(accentBar, accentColor) {
        if (accentBar) {
            Modifier.drawWithContent {
                drawContent()
                drawRect(
                    color = accentColor,
                    topLeft = Offset.Zero,
                    size = Size(AccentBarWidth.toPx(), size.height)   // full-bleed, uafhængig af padding
                )
            }
        } else {
            Modifier
        }
    }
    val bg = when (emphasis) {
        RowEmphasis.Normal -> Color.Transparent
        RowEmphasis.Selected -> MaterialTheme.colorScheme.primaryContainer
        RowEmphasis.Focused -> MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
        RowEmphasis.Dragging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    }
// #4 (audit AC3): deterministisk pressed-state + haptik på klikbare rækker.
// ripple() eksplicit (stol ikke på combinedClickable-default — audit observerede
// fravær). Haptik = TextHandleMove (let tap-konvention, jf. nav/segment-taps);
// LongPress forbliver reserveret til drag-start (U27). onLongClick får INGEN
// haptik her (drag-haptik ejes af call-site's longPressDraggableHandle).
    val haptic = LocalHapticFeedback.current
    val rowInteractionSource = remember { MutableInteractionSource() }
    val wrappedOnClick = onClick?.let { cb ->
        {
            haptic.perform(TouchRole.TICK)
            cb()
        }
    }
    val isClickable = onClick != null || onLongClick != null
    Box {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .background(bg)
                .then(accentModifier)
                .then(
                    if (isClickable) {
                        Modifier.combinedClickable(
                            interactionSource = rowInteractionSource,
                            indication = ripple(bounded = true),
                            onClick = { wrappedOnClick?.invoke() },
                            onLongClick = onLongClick?.let { { it() } }
                        )
                    } else Modifier
                )
                .padding(start = startPadding, end = endPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading?.invoke(this)
            CompositionLocalProvider(LocalRowEmphasis provides emphasis) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    content()
                }
            }
            trailing?.invoke(this)
        }
        if (dragHandleModifier != null) RowDragZone(dragHandleModifier)
    }
    if (showDivider) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// #2 (audit + K13): recency/status er PROSE ("Not started yet", "Last trained 2d
// ago") → Inter, aldrig mono. RowMeta (DataFontFamily) forbliver til rene
// data-strenge (vægt×reps, brand-tags) i log/builder. 12sp Inter Normal = svagere
// vægt end RowSubtitle's Medium → relativt hierarki bevaret (K13). Farve
// uændret onSurfaceVariant (≈8.8:1 på background — kontrast-AC allerede opfyldt).
@Composable
internal fun RowStatus(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            // design-rules:allow K13-fontsize — 12sp Normal Inter is bodySmall exactly, EXCEPT
            // for lineHeight: bodySmall is 16sp and this copy keeps bodyMedium's 20sp. Both this
            // and RowSubtitle are maxLines = 1 inside rows whose height is driven by
            // SetRowHeight, so swapping would change the line box under two shared row
            // components at once. Closing this properly means the owner deciding whether the
            // 12sp tier keeps 20sp leading — a K5 consistency decision, not a cleanup.
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

// ─── PRIMITIVE 2: IronLogGroupHeader ────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IronLogGroupHeader(
    modifier: Modifier = Modifier,
    uppercaseLabel: Boolean = false,
    title: String = "",
    count: Int? = null,
    expanded: Boolean? = null,              // null = statisk (ingen chevron); ellers ekspanderbar
    tonal: Boolean = true,
    containerColor: Color? = null,
    // P-05: additiv override af LABEL-farven (ikke containerColor). null = uændret
    // adfærd, så de øvrige kaldsteder er visuelt urørte; kun kaldsteder der
    // eksplicit sender en værdi, flytter sig væk fra primary.
    labelColor: Color? = null,
    horizontalPadding: Dp = ScreenPadding,
    verticalPadding: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    dragHandleModifier: Modifier? = null,
    // BLD-04: what the chevron expands, for a screen reader. Only meaningful together with
    // [expanded]; null keeps the bare "Expand"/"Collapse" the other call sites already render.
    chevronTargetName: String? = null,
    leading: @Composable (RowScope.() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable (ColumnScope.() -> Unit)? = null
) {
    val isClickable = onClick != null || onLongClick != null
    val explicitColor = containerColor
    val resolvedColor = explicitColor
        ?: if (tonal) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
    val resolvedElevation = when {
        explicitColor != null -> 0.dp
        tonal -> 2.dp
        else -> 0.dp
    }
    Surface(color = resolvedColor, tonalElevation = resolvedElevation, modifier = modifier.fillMaxWidth()) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    .then(
                        if (isClickable) {
                            Modifier.combinedClickable(
                                onClick = { onClick?.invoke() },
                                onLongClick = onLongClick?.let { { it() } }
                            )
                        } else Modifier
                    )
                    // BLD-01: the drag handle sits on the ROW, not on a [RowDragZone] overlay.
                    //
                    // The overlay was a transparent Box covering the left 33% — 129.6dp on a
                    // 393dp day header, which is the whole title and all of "N Exercises". It was
                    // drawn after the Row inside this same Box, and Compose's hit test short-
                    // circuits on the topmost child that contains the pointer, so every tap in
                    // that third went to the handle and died there. The handle does nothing with a
                    // short tap, so the row simply did not respond. Measured on one row at one y:
                    // x=200px did nothing, x=450px expanded. The accessibility tree was no help
                    // and actively misleading — it reported clickable="true" across the dead zone
                    // the whole time, because semantics do not model an overlay.
                    //
                    // On one node there is one hit target: the tap reaches `combinedClickable`,
                    // and a long press reaches the handle. Order matters and this is the reason
                    // the handle comes last: for the Main pass Compose dispatches pointer
                    // modifiers in reverse chain order, so the handle sees the gesture first and
                    // can claim a drag, while a short tap it never claims falls through to the
                    // click above it.
                    //
                    // The price, accepted by the owner 2026-08-12: a long press ANYWHERE on the
                    // header starts a reorder, not just in the old left third. Nothing new is
                    // drawn, which is what made this the option that changes no pixels.
                    //
                    // [RowDragZone] is untouched and still used by [IronLogRow], where the same
                    // overlay is harmless — those rows have no row-level click for it to swallow.
                    .then(dragHandleModifier ?: Modifier)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading?.invoke(this)
                if (content != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        content()
                    }
                } else {
                    Text(
                        text = if (uppercaseLabel) title.uppercase(Locale.ENGLISH) else title,
                        style = if (uppercaseLabel) MaterialTheme.typography.labelLarge
                        else MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = labelColor
                            ?: if (uppercaseLabel) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (count != null) {
                    Spacer(Modifier.width(8.dp))
                    RowCountBadge(count)
                }
                trailing?.invoke(this)
                if (expanded != null) {
                    // PB5: 8dp, matching the gap the builder's day row now uses between its own
                    // trailing controls. At 4dp the chevron crowded whatever the row put last —
                    // on the day row that is the "⋮" menu, so the destructive control had 16dp
                    // of clearance on one side and 4dp on the other, with the tighter side
                    // facing the control tapped most often.
                    Spacer(Modifier.width(8.dp))
                    RowChevron(expanded, chevronTargetName)
                }
            }
        }
    }
    if (!tonal && explicitColor == null) {   // divider udenfor Surface (original adfærd)
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// ─── MENU HEADER ────────────────────────────────────────────────────────────
// P-01: en overflow-menu skal navngive sin ophavsrække. Ikke-klikbar overskrift
// øverst i DropdownMenu, adskilt fra menupunkterne af en divider på call-site.
// widthIn(max) holder menuen på DropdownMenu-bredde ved lange programnavne;
// heading() gør den til navigations-landmark og aldrig til en knap for TalkBack.
@Composable
internal fun RowMenuHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .widthIn(max = 240.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { heading() }
    )
}

@Composable
internal fun RowTitle(
    text: String,
    modifier: Modifier = Modifier,               // M4: bær long-press / padding fra builder-navn; Compose-konvention (modifier efter required)
    maxLines: Int = 1,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = fontWeight,                 // U26/K13: variant-rækker sender Medium
        color = titleColorFor(LocalRowEmphasis.current),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            // design-rules:allow K13-fontsize — 12sp MEDIUM has no token at all. bodySmall is
            // 12sp Normal, and the weight is what separates a subtitle from the status text in
            // RowStatus above. Same owner decision as that one; they should be settled together.
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowTrailingIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true
) {
    // ID #1: Eksplicit 48×48dp M3 IconButton touch-target med minimum 8dp padding til tilstødende tekst
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .padding(start = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun RowInstruction(text: String) {           // log-kort targetDisplay ("→ 140×5 @8.0")
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        // #4: TextBlue ≈8.7:1 (lys) / ≈9:1 (mørk) — 7:1-målet under genskin.
        color = TextBlue,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowMeta(text: String) {                  // collapsed preview, brand 3. linje
    // labelSmall er allerede DataFontFamily + "tnum" i Theme.kt — intet redundant copy (K5)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowChevron(expanded: Boolean, targetName: String? = null) {
    val degrees by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rowChevron"
    )
    // BLD-04: five day headers each announced a bare "Expand", and so did every other expandable
    // row in the app. The glyph is not the click target — the row is — so this description is all
    // a screen reader has to tell one collapsed section from the next. [targetName] stays optional
    // because the caller that has no name for its section is better served by the bare verb than
    // by a wrong one.
    val verb = if (expanded) "Collapse" else "Expand"
    Icon(
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = if (targetName != null) "$verb $targetName" else verb,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .size(20.dp)
            .rotate(degrees)
    )
}

@Composable
internal fun RowCountBadge(count: Int) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}


@Composable
internal fun RowProgressBadge(done: Int, total: Int) {
    val allDone = done == total
    val inProgress = done > 0 && done < total
    val notStarted = done <= 0
    // #3 (audit): non-interactive status chip. The bare outline circle read as a
    // radio/checkbox (misleading affordance). Chip container + always-visible
    // fraction remove the control reading; no clickable/ripple, no clickable
    // semantics. notStarted carries the number alone (text channel, S10);
    // partial/done keep a grayscale-separable glyph. U21 colors preserved.
    val statusIcon = when {
        allDone -> Icons.Filled.CheckCircle
        notStarted -> null
        else -> Icons.Filled.Circle
    }

    val (bgColor, borderStroke, contentColor) = when {
        allDone -> Triple(
            signalPalette(SignalRole.SUCCESS).base.copy(alpha = 0.12f),
            BorderStroke(1.dp, signalPalette(SignalRole.SUCCESS).base.copy(alpha = 0.5f)),
            signalPalette(SignalRole.SUCCESS).onTint
        )
        inProgress -> Triple(
            signalPalette(SignalRole.WARNING).base.copy(alpha = 0.12f),
            BorderStroke(1.dp, signalPalette(SignalRole.WARNING).base.copy(alpha = 0.5f)),
            signalPalette(SignalRole.WARNING).onTint
        )
        else -> Triple(
            Color.Transparent,
            BorderStroke(1.dp, SlateGray),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(4.dp),
        border = borderStroke
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clearAndSetSemantics { contentDescription = "$done of $total sets logged" }
        ) {
            if (statusIcon != null) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (allDone) 16.dp else 12.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = "$done/$total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = contentColor
            )
        }
    }
}


@Composable
internal fun RowProgressionTag(icon: ImageVector, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label.uppercase(Locale.ENGLISH),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

