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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.RowMenuHeader
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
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
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) },
            title = { Text("Delete Program?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove \"$deleteName\" and all associated training days.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(uiState.showDeleteConfirmForId!!))
                }) {
                    Text(
                        "DELETE",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) }) {
                    Text("CANCEL")
                }
            }
        )
    }

    if (uiState.showActivateConfirmForId != null) {
        val activateName = uiState.programs
            .find { it.program.id == uiState.showActivateConfirmForId }
            ?.program?.name ?: "this program"
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) },
            title = { Text("Activate Program?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Set \"$activateName\" as your active program? Your next logged sessions will follow this program's plan.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(uiState.showActivateConfirmForId!!))
                }) {
                    Text(
                        "ACTIVATE",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) }) {
                    Text("CANCEL")
                }
            }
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
            ExtendedFloatingActionButton(
                expanded = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCreateNewProgram()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                text = {
                    Text(
                        "Create Program",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                // P-08: knappen stod i primaryContainer (#DBEAFE) på background
                // (#E9ECF0) — 1,19:1 flade mod baggrund, langt under AC1's 3:1.
                // FIX-P08-B: det tema-bevidste grå-par der afløste den, ramte
                // 8,70:1/13,01:1 og overopfyldte dermed AC1's gulv så meget at
                // FAB'en blev skærmens TUNGESTE element i begge temaer — AC3
                // fejlede. Nu ét enkelt gray-500 (se Theme.kt for målingerne):
                // 4,08:1 light / 3,97:1 dark flade mod baggrund, 4,83:1 label mod
                // flade. Stadig tydelig, stadig ikke solid blå, men ikke længere
                // tungere end "Continue", som forbliver skærmens eneste solide
                // primary (AC3 / P-03.2). Position og størrelse er urørt — den
                // bliver i tommelzonen nederst til højre.
                containerColor = NeutralActionContainer,
                contentColor = NeutralActionContent,
                modifier = Modifier.height(SecondaryActionHeight)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val (activePrograms, inactivePrograms) = uiState.programs.partition { it.program.isActive }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 96.dp)   // #6: ≥88dp gulv; sidste række fri under FAB ved scroll-bund
            ) {
                if (activePrograms.isNotEmpty()) {
                    stickyHeader(key = "active_header") {
                        // P-05: sektionsoverskrifter er statisk tekst og må ikke bære
                        // handlingsfarven. Versal + Bold bevares som hierarkisignal;
                        // kun hue'en flyttes til den neutrale onSurface.
                        IronLogGroupHeader(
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
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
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
                        IronLogGroupHeader(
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
            OutlinedTextField(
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
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: (Long) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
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
        modifier = Modifier.height(IntrinsicSize.Min),
        accentBar = summary.program.isActive,
        minHeight = ProgramRowMinHeight,
        // P-01: mens menuen er åben, bærer ophavsrækken en tonal flade
        // (RowEmphasis.Focused = eksisterende primary/HighlightAlpha — ingen ny hue).
        emphasis = if (menuExpanded) RowEmphasis.Focused else RowEmphasis.Normal,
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
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartWorkout(summary.program.id)
                    },
                    modifier = Modifier.height(PrimaryActionHeight),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    onClick = { menuExpanded = true },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options for ${summary.program.name}"
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    offset = DpOffset(0.dp, 4.dp)
                ) {
                    // P-01: menuen navngiver sit program. Ikke-klikbar overskrift.
                    RowMenuHeader(summary.program.name)
                    HorizontalDivider()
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
                            menuExpanded = false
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
                            menuExpanded = false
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