package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogNeutralExtendedFab
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.RowMenuHeader
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.theme.NeutralActionContainer
import com.example.mymenuapp.ui.theme.NeutralActionContent
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// P-07: null-datoen har ikke længere en tekst. Den bar kun fraværet af data og
// blev gentaget på fem rækker i træk; returnerer nu null, så kaldstedet kan
// udelade linjen helt frem for at rendere en pladsholder. Returtypen er
// String? netop for at "Not started yet" ikke overlever som død streng.
private fun formatRecency(lastTrainedDate: LocalDate?): String? {
    if (lastTrainedDate == null) return null
    val days = ChronoUnit.DAYS.between(lastTrainedDate, LocalDate.now())
    return when {
        days <= 0L -> "Trained today"
        days == 1L -> "Last trained 1d ago"
        days < 7L -> "Last trained ${days}d ago"
        days < 30L -> "Last trained ${days / 7}w ago"
        else -> "Last trained ${days / 30}mo ago"
    }
}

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
private val MenuScrimColor = Color.Black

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
private const val MenuScrimAlpha = 0.50f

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
private fun Modifier.menuScrim(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingProgramListScreen(
    onBack: () -> Unit,
    onNavigateToProgramBuilder: (Long) -> Unit,
    onCreateNewProgram: () -> Unit,
    onStartWorkout: (Long) -> Unit,
    viewModel: TrainingProgramListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    // FIX-P02-A: menuens åbenhed er hoistet fra ProgramRow op på skærmen, fordi
    // dæmpningen af de ØVRIGE elementer (de andre rækker, begge sticky headers,
    // sektions-divideren og FAB'en) kræver at de kender den. `Long?` frem for et
    // `Boolean` pr. række: id'et udpeger samtidig ophavsrækken, som er den ene
    // ting der IKKE må dæmpes.
    //
    // Den bliver på skærmniveau og går IKKE i ViewModel'en. Menuens åbenhed er
    // transient view-state — den skal dø med denne composition, ikke overleve i
    // en state holder der også ejer programmerne.
    var openMenuForId by remember { mutableStateOf<Long?>(null) }
    val anyMenuOpen = openMenuForId != null

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is TrainingProgramListEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }

                is TrainingProgramListEffect.NavigateToEdit -> {
                    onNavigateToProgramBuilder(effect.programId)
                }
            }
        }
    }

    if (uiState.showDeleteConfirmForId != null) {
        // P-01 (Fase 1-gate "destruktiv sikkerhed"): menuen navngiver sit program,
        // men menuen lukker når Delete trykkes. Dialogen er det SIDSTE checkpoint
        // før permanent datatab og skal derfor bære navnet videre. Samme opslag
        // som Activate-dialogen nedenfor — ingen ny mekanisme.
        val deleteName = uiState.programs
            .find { it.program.id == uiState.showDeleteConfirmForId }
            ?.program?.name ?: "this program"
        IronLogConfirmDialog(
            title = "Delete Program?",
            body = "This will permanently remove \"$deleteName\" and all associated training days.",
            confirmLabel = "DELETE",
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(uiState.showDeleteConfirmForId!!))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) }
        )
    }

    if (uiState.showActivateConfirmForId != null) {
        val activateName = uiState.programs
            .find { it.program.id == uiState.showActivateConfirmForId }
            ?.program?.name ?: "this program"
        // destructive = false: activating loses nothing. This dialog already tinted its confirm
        // with `primary` rather than `error`, so it was the one already saying so.
        IronLogConfirmDialog(
            title = "Activate Program?",
            body = "Set \"$activateName\" as your active program? Your next logged sessions will follow this program's plan.",
            confirmLabel = "ACTIVATE",
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(uiState.showActivateConfirmForId!!))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) },
            destructive = false
        )
    }

    // P-13: omdøbning kostede før en fuld navigation til ProgramBuilderScreen —
    // appens tungeste skærm — for en ét-felts opgave. Dialogen holder løfteren
    // på listen og på samme scroll-position. Navnet slås op på samme måde som
    // de to dialoger ovenfor; ingen ny mekanisme.
    val renameId = uiState.showRenameForId
    if (renameId != null) {
        val currentName = uiState.programs
            .find { it.program.id == renameId }
            ?.program?.name ?: ""
        RenameProgramDialog(
            currentName = currentName,
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissRenameDialog) },
            onConfirm = { newName ->
                viewModel.onEvent(
                    TrainingProgramListEvent.OnConfirmRenameProgram(renameId, newName)
                )
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionColor = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.large
                )
            }
        },
        topBar = {
            CompactIndustrialTopBar(
                title = "MY PROGRAMS",
                onBack = onBack
                // actions removed – CREATE now in FAB
            )
        },
        floatingActionButton = {
            IronLogNeutralExtendedFab(
                expanded = fabExpanded,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCreateNewProgram()
                },
                text = {
                    Text(
                        "Create Program",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                contentDescription = "Create Program",
                modifier = Modifier
                    .menuScrim(anyMenuOpen, FloatingActionButtonDefaults.extendedFabShape)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingArea(modifier = Modifier.fillMaxSize(), label = "Loading programs")
        } else {
            val (activePrograms, unsortedInactive) = uiState.programs.partition { it.program.isActive }

            // LST-05: INACTIVE stod alfabetisk, mens hver række viste sin recency uden at den
            // betød noget for rækkefølgen. Ejeren valgte senest-trænet-først: de programmer man
            // reelt skifter mellem, kommer øverst, og de fem der aldrig er kørt holder op med at
            // ligge foran det man brugte for en måned siden.
            //
            // Tre trin, og det midterste er det eneste ejeren tog stilling til. De fem uden
            // historik skal stadig sorteres på noget indbyrdes; alfabetisk efter dem med historik
            // er den eneste rækkefølge der er stabil mellem to besøg, og den er skrevet ned i
            // owner_decisions.md frem for besluttet i stilhed.
            //
            // `remember` på listen, ikke på sorteringen alene: comparatoren er billig, men
            // partition + sortedWith kører ellers ved hver recomposition af skærmen, og listen
            // rekomponerer hver gang en menu åbnes eller lukkes (openMenuForId).
            val inactivePrograms = remember(unsortedInactive) {
                unsortedInactive.sortedWith(
                    compareBy<ProgramSummary> { it.lastTrainedDate == null }
                        .thenByDescending { it.lastTrainedDate ?: LocalDate.MIN }
                        .thenBy { it.program.name }
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                if (activePrograms.isNotEmpty()) {
                    stickyHeader(key = "active_header") {
                        // P-05: sektionsoverskrifter er statisk tekst og må ikke bære
                        // handlingsfarven. Versal + Bold bevares som hierarkisignal;
                        // kun hue'en flyttes til den neutrale onSurface.
                        // FIX-P02-A: headeren er sticky og kan derfor ligge lige over
                        // eller under menufladen. Den dæmpes med resten af grunden;
                        // `labelColor` er urørt, kun dens tegning dæmpes.
                        IronLogGroupHeader(
                            modifier = Modifier.menuScrim(anyMenuOpen),
                            uppercaseLabel = true,
                            title = "ACTIVE",
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(
                        items = activePrograms,
                        key = { it.program.id }
                    ) { summary ->
                        ProgramRow(
                            summary = summary,
                            // FIX-P02-A: åbenheden kommer nu udefra. Rækken kender
                            // ikke listen — skærmen fortæller den om DEN bærer
                            // menuen (og dermed P-01's Focused-markering, uændret)
                            // eller er trådt tilbage til grund. Ophavsrækken er
                            // aldrig dæmpet: isDimmed er falsk præcis når
                            // isMenuOpen er sand (AC3 / P-01.2).
                            isMenuOpen = openMenuForId == summary.program.id,
                            isDimmed = anyMenuOpen && openMenuForId != summary.program.id,
                            onMenuOpen = { openMenuForId = summary.program.id },
                            onMenuDismiss = { openMenuForId = null },
                            onEdit = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnEditProgram(summary.program.id)
                                )
                            },
                            onActivate = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnActivateProgram(summary.program.id)
                                )
                            },
                            onRename = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnRequestRenameProgram(summary.program.id)
                                )
                            },
                            onDelete = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnRequestDeleteProgram(summary.program.id)
                                )
                            },
                            onStartWorkout = { programId -> onStartWorkout(programId) }
                        )
                    }
                }

                if (inactivePrograms.isNotEmpty()) {
                    item(key = "section_divider") {
                        // Var en HorizontalDivider med 8dp luft over og under. Den var
                        // den ANDEN linje på stedet: IronLogRow tegner selv en 0,5dp
                        // divider efter hver række (showDivider defaulter til true, og
                        // ProgramRow sætter den ikke), så det sidste aktive program
                        // sluttede i én linje, hvorefter denne lagde en til 8dp under.
                        //
                        // Dubletten er gammel, men var usynlig: begge linjer målte
                        // 1,20:1 mod fladen. Da outlineVariant blev rettet til
                        // DividerHairline (2,53:1 / 2,25:1), blev det ikke kun linjen
                        // der kom frem, men PARRET. Fundet af brugeren på skærmen samme
                        // dag.
                        //
                        // Sektionsskellet mangler ikke noget uden den: rækken over ender
                        // i sin egen linje, og INACTIVE-headeren under er en fyldt
                        // surfaceVariant-flade på mindst 48dp. Tilbage står kun luften,
                        // som er det eneste af de tre der ikke blev sagt to gange.
                        //
                        // Ingen menuScrim: en gennemsigtig Spacer har intet at dæmpe, og
                        // AC4 forbyder netop dæmpning af tomme områder.
                        Spacer(Modifier.height(16.dp))
                    }
                    stickyHeader(key = "inactive_header") {
                        // P-05: samme neutralisering som ACTIVE ovenfor.
                        // P-04: "ARCHIVE" beskrev ikke sit indhold — fem af seks
                        // rækker var aldrig kørt, og "archive" læses som kasseret.
                        // "INACTIVE" er komplementet til "ACTIVE" ovenfor og dækker
                        // både aldrig-kørte og fravalgte programmer.
                        // BEVIDST UDEN antal: `count`-parameteren findes på
                        // komponenten, men den renderer et RowCountBadge i
                        // primaryContainer/onPrimaryContainer — altså blå,
                        // ikke-interaktiv tekst i selve sektionsoverskriften.
                        // Det er præcis det FIX-P05-A forbyder ("blå må ikke bære
                        // ikke-interaktiv TEKST"), så antallet må ikke sættes på
                        // igen via `count`. Rækketællingen aflæses af listen selv.
                        // FIX-P02-A: samme dæmpning som ACTIVE-headeren ovenfor.
                        IronLogGroupHeader(
                            modifier = Modifier.menuScrim(anyMenuOpen),
                            uppercaseLabel = true,
                            title = "INACTIVE",
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(
                        items = inactivePrograms,
                        key = { it.program.id }
                    ) { summary ->
                        ProgramRow(
                            summary = summary,
                            // FIX-P02-A: åbenheden kommer nu udefra. Rækken kender
                            // ikke listen — skærmen fortæller den om DEN bærer
                            // menuen (og dermed P-01's Focused-markering, uændret)
                            // eller er trådt tilbage til grund. Ophavsrækken er
                            // aldrig dæmpet: isDimmed er falsk præcis når
                            // isMenuOpen er sand (AC3 / P-01.2).
                            isMenuOpen = openMenuForId == summary.program.id,
                            isDimmed = anyMenuOpen && openMenuForId != summary.program.id,
                            onMenuOpen = { openMenuForId = summary.program.id },
                            onMenuDismiss = { openMenuForId = null },
                            onEdit = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnEditProgram(summary.program.id)
                                )
                            },
                            onActivate = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnActivateProgram(summary.program.id)
                                )
                            },
                            onRename = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnRequestRenameProgram(summary.program.id)
                                )
                            },
                            onDelete = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnRequestDeleteProgram(summary.program.id)
                                )
                            },
                            onStartWorkout = { programId -> onStartWorkout(programId) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * P-13: Rename-dialogen. Følger de to eksisterende AlertDialogs på skærmen —
 * titel i Bold, TextButton med versal label, "CANCEL" som dismiss.
 *
 * Confirm-knappen er `primary`, ikke `error`: Rename er ikke destruktiv, og
 * titlen er konstaterende ("Rename Program"), ikke et spørgsmål som de to
 * bekræftelsesdialoger — der SPØRGES ikke om lov, der redigeres.
 *
 * Tekstfeltets tilstand (TextFieldValue, markering, fokus) bor her og ikke i
 * ViewModel'en: det er transient redigeringstilstand, som forsvinder med
 * dialogen. ViewModel'en ejer kun HVILKET program der omdøbes.
 */
@Composable
private fun RenameProgramDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    // TextFieldValue frem for String: markeringen er en del af værdien, og
    // selection = hele navnet betyder at ét tastetryk overskriver det (spec:
    // "forudfyldt med det nuværende navn og markeret"). Med en ren String kan
    // markeringen ikke sættes.
    var fieldValue by remember(currentName) {
        mutableStateOf(
            TextFieldValue(
                text = currentName,
                selection = TextRange(0, currentName.length)
            )
        )
    }
    // Constraint frem for fejlbesked (Norman): knappen er død ved tomt eller
    // kun-whitespace navn i stedet for at fejle bagefter. ViewModel'en holder
    // den samme invariant uafhængigt af denne knap.
    val canConfirm = fieldValue.text.isNotBlank()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Program", fontWeight = FontWeight.Bold) },
        text = {
            IronLogTextField(
                value = fieldValue,
                onValueChange = { fieldValue = it },
                // Et programnavn er én linje; Done frem for et newline, så
                // tastaturets bekræft-tast gør det samme som knappen og
                // dialogen kan lukkes enhåndigt uden at flytte tommelen.
                singleLine = true,
                label = { Text("Program name") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { if (canConfirm) onConfirm(fieldValue.text) }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(fieldValue.text) },
                enabled = canConfirm
            ) {
                Text(
                    "RENAME",
                    // Farven følger enabled-tilstanden manuelt, fordi den er sat
                    // eksplicit på Text'en (samme mønster som DELETE/ACTIVATE
                    // ovenfor) og derfor ikke arver TextButton's disabled-farve.
                    color = if (canConfirm) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}

// P-01: rækkehøjden er delt mellem IronLogRow og ⋮-ankeret, så menuen hænger
// fast på hele rækken og ikke kun på ikonets egne 48dp. Bemærk: dette er
// rækkens MINIMUM (IronLogRow bruger heightIn), ikke dens højde — ankeret må
// derfor ikke hardcodes til denne værdi, se FIX-P01-A i ProgramRow.
private val ProgramRowMinHeight = 64.dp

@Composable
fun ProgramRow(
    summary: ProgramSummary,
    // FIX-P02-A: menuens åbenhed var før `var menuExpanded by remember` her.
    // Den er hoistet til skærmen, fordi de øvrige elementer skal dæmpes mens
    // den er åben, og en række ikke kan kende sine søskende. Rækken tager to
    // uafhængige flag frem for ét: `isMenuOpen` (jeg bærer menuen) og
    // `isDimmed` (en ANDEN bærer den). De er aldrig sande samtidig.
    isMenuOpen: Boolean,
    isDimmed: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: (Long) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    IronLogRow(
        // FIX-P01-A: rækken er heightIn(min), ikke height — et to-linjers
        // programnavn gør den højere end ProgramRowMinHeight. IntrinsicSize.Min
        // binder rækkens højde til dens egen målte indholdshøjde (gulvet på 64dp
        // overlever, fordi heightIn ligger indenfor og coercer opad) og gør
        // samtidig maxHeight BUNDET for børnene — det er præcis det, en
        // LazyColumn ellers ikke giver, og dermed det der får fillMaxHeight()
        // på ⋮-ankeret nedenfor til at virke. Valgt frem for at måle højden til
        // en state i IronLogRow: ren layout-mekanik, ingen ekstra frame, og
        // ingen feedback-loop (et anker hvis højde stammer fra rækkens højde
        // ville låse rækken fast på sit hidtil højeste indhold).
        // FIX-P02-A: `menuScrim` er en ren draw-modifier og lægges EFTER
        // height(IntrinsicSize.Min), men tilføjer intet layout-niveau — den kan
        // derfor ikke flytte FIX-P01-A's kæde. Ophavsrækken får aldrig
        // dæmpningen (isDimmed er falsk for den), så P-01.2's markering står
        // udæmpet tilbage som den eneste figur på skærmen ved siden af menuen.
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .menuScrim(isDimmed),
        accentBar = summary.program.isActive,
        minHeight = ProgramRowMinHeight,
        // P-01: mens menuen er åben, bærer ophavsrækken en tonal flade
        // (RowEmphasis.Focused = eksisterende primary/HighlightAlpha — ingen ny hue).
        // FIX-P02-A: afledt af parameteren i stedet for lokal state; markeringen
        // og dens token er uændrede.
        emphasis = if (isMenuOpen) RowEmphasis.Focused else RowEmphasis.Normal,
        onClick = onEdit,
        trailing = {
            Spacer(Modifier.width(8.dp))
            // #1: ACTIVE → skærmens eneste solide primary (north star). 56dp =
            // PrimaryActionHeight (K14). P-03: ARCHIVE har nu en SYNLIG sekundær
            // Activate — outlined/tonal, 48dp (SecondaryActionHeight), aldrig solid
            // blå, så Continue forbliver skærmens eneste solide primary.
            // P-12: knappen er efter Trin B den ENESTE vej til Activate — menuens
            // duplikat er fjernet. Bekræftelsesdialogen ligger på denne vej og er
            // uændret; den er stadig slip-beskyttelsen.
            if (summary.program.isActive) {
                IronLogPrimaryButton(
                    text = "Continue",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartWorkout(summary.program.id)
                    },
                    icon = Icons.Default.PlayArrow,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                )
                Spacer(Modifier.width(4.dp))
            } else {
                // P-03: knappen bærer sit programnavn for TalkBack, så seks ens
                // "Activate" i listen ikke bliver uskelnelige. Let haptik
                // (TextHandleMove) = samme tap-konvention som rækkeklik; LongPress
                // er reserveret til de tunge handlinger (Continue / Create).
                // icon = null: teksten alene, så knappen ikke låner Continue's
                // ▶-glyph og dermed dens visuelle vægt.
                IronLogSecondaryButton(
                    text = "Activate",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActivate()
                    },
                    modifier = Modifier.semantics {
                        contentDescription = "Activate ${summary.program.name}"
                    },
                    icon = null,
                    // Rækkefladen er tonal (surfaceVariant/Focused), ikke ren
                    // background — primary på den flade er for svag. Fuld
                    // onPrimaryContainer + primary-kant løfter kontrasten uden at
                    // introducere en ny hue.
                    //
                    // UI2-#15: contentColor-overstyringen er væk, fordi
                    // onPrimaryContainer nu ER defaulten — den halvdel af
                    // begrundelsen gælder hver eneste sekundærknap, ikke kun
                    // denne. Kun kanten er stadig emfase: fuld primary mod
                    // defaultens 0,7 alfa (5,17:1 mod 3,10:1 i light).
                    borderColor = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
            }
            // #5: RowTrailingIconButton = 48dp hit-rect (allerede SSOT); glyph 20dp
            // bevaret (K16 — afviger bevidst fra audit's 24dp, se bro).
            // P-01: ankeret fylder rækkens fulde højde, så menuen åbner under
            // ophavsrækken frem for midt i den. contentAlignment = Center holder
            // ⋮-glyphen på sin oprindelige plads — uden den glider den opad.
            // FIX-P01-A: fillMaxHeight() i stedet for height(ProgramRowMinHeight),
            // så ankeret følger rækkens FAKTISKE højde også når titlen ombryder
            // til to linjer. Virker kun sammen med IntrinsicSize.Min ovenfor.
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                RowTrailingIconButton(
                    onClick = onMenuOpen,
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options for ${summary.program.name}"
                )
                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = onMenuDismiss,
                    offset = DpOffset(0.dp, 4.dp)
                ) {
                    // P-01: menuen navngiver sit program. Ikke-klikbar overskrift.
                    RowMenuHeader(summary.program.name)
                    HorizontalDivider()
                    // LST-03: rækkens eget klik åbnede builderen uden at sige det med et ord —
                    // ingen chevron, intet navn, ingenting. Rækken så ud som en beholder for
                    // Continue/Activate og ⋮, og menuen tilbød Rename og Delete, altså alt
                    // undtagen den handling rækken faktisk udfører. Nu navngiver den sig selv, og
                    // rækkeklikket er en genvej frem for den eneste vej.
                    //
                    // Dette er IKKE P-12's fejl igen. Menuens Activate blev fjernet fordi rækkens
                    // egen Activate-knap lå 15dp derfra og gjorde nøjagtig det samme. Edit har
                    // ingen synlig tvilling — det er hele fundet.
                    //
                    // `Tune` og ikke `Edit`: blyanten er allerede Rename i punktet nedenunder, og
                    // to blyanter i én menu adskiller ikke "skift navnet" fra "lav programmet om".
                    // Tune er appens eget ikon for at justere planen (builderens Progression
                    // Strategy bruger det).
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Edit") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Tune,
                                null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            onMenuDismiss()
                            onEdit()
                        }
                    )
                    // P-12: menuens Activate er FJERNET. Den var funktionelt
                    // identisk med rækkens egen Activate-knap ~15dp derfra —
                    // samme onActivate, samme bekræftelsesdialog, altid samtidig
                    // synlige. Der fandtes ingen tilstand hvor menuens vej var
                    // den eneste. Rækkens knap og dens dialog er urørte.
                    // P-13: Rename overtager pladsen som menuens konstruktive
                    // punkt — på BÅDE aktive og inaktive rækker, derfor uden
                    // isActive-betingelse. Det er nu grunden til at menuen
                    // overhovedet findes: den har et selvstændigt, ikke-
                    // destruktivt formål frem for ren redundans.
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Rename") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Edit,
                                null,
                                // onSurface, ALDRIG error: Rename hører ikke til
                                // den destruktive gruppe. Samme dobbeltkodning
                                // (ikon + tekst) og samme 18dp-glyph som det
                                // Activate-punkt der er fjernet ovenfor, så
                                // punktet kan skelnes fra Delete uden farvesyn.
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            onMenuDismiss()
                            onRename()
                        }
                    )
                    // P-02: 12dp over + 12dp under = 24dp luft mellem den
                    // konstruktive og den destruktive gruppe. Flyttet UD af den
                    // fjernede isActive-blok, så skellet nu altid står mellem
                    // Rename og Delete — menuen er dermed identisk på begge
                    // rækketyper. P-02 AC1 adskiller igen noget reelt.
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    DropdownMenuItem(
                        // P-02: eksplicit gulv, så begge punkter er lige høje og
                        // ≥48dp-kravet overlever en M3-opgradering.
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            onDelete()
                            onMenuDismiss()
                        }
                    )
                }
            }
        }
    ) {
        RowTitle(
            text = summary.program.name,
            maxLines = 2,
            fontWeight = if (summary.program.isActive) FontWeight.Bold else FontWeight.Medium
        )
        val structure = remember(summary.daysCount, summary.exerciseCount) {
            buildString {
                append(summary.daysCount)
                append(if (summary.daysCount == 1) " day" else " days")
                append(" · ")
                append(summary.exerciseCount)
                append(if (summary.exerciseCount == 1) " exercise" else " exercises")
            }
        }
        RowSubtitle(structure)
        // P-07: rækker uden træningshistorik får slet ingen status-linje — den
        // frigjorte plads bliver til en kortere række, ikke til ekstra luft
        // (Column'ens spacedBy(2.dp) forsvinder sammen med barnet). Rækker MED
        // historik beholder deres recency uændret.
        // FIX-P01-A holder: gulvet er `heightIn(min = ProgramRowMinHeight)` INDE i
        // IronLogRow, og `height(IntrinsicSize.Min)` udenom spørger den samme
        // kæde om dens minimum-intrinsic-højde — den er nu max(64dp, 46dp) = 64dp
        // i stedet for max(64dp, 68dp) = 68dp. Rækken bliver altså 4dp lavere,
        // men maxHeight er stadig BUNDET, så ⋮-ankerets fillMaxHeight() måler
        // stadig hele rækken og menuen åbner stadig under dens underkant.
        val recency = remember(summary.lastTrainedDate) { formatRecency(summary.lastTrainedDate) }
        if (recency != null) {
            RowStatus(recency)   // #2: prose i Inter, ikke mono (K13). structure-linjen forbliver RowSubtitle (allerede Inter).
        }
    }
}