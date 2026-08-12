# UI-mønstre — konsistens-audit 2026-08-10

Spørgsmålet var: hvilke UI-mønstre bruges ikke konsekvent, og hvilke mangler helt?

Målt i koden, ikke på screenshots. Alle tal kan efterprøves med de kommandoer der står ved
hvert fund. Intet er rettet — dette er til triage.

| # | Fund | Alvor |
|---|---|---|
| P1 | Der findes ingen primærknap-komponent — 16 rå `Button(` styler sig hver for sig | Højest |
| P2 | Loading vises på tre forskellige måder | Synligt |
| P3 | Tom-tilstand er centraliseret og omgås alligevel | Synligt |
| P4 | 20 `AlertDialog(` uden fælles bekræftelses-komponent | Vedligehold |
| P5 | To parallelle måder at fortælle brugeren at noget gik galt | Uafklaret |
| P6 | To reelt døde komponenter, fire unødigt offentlige | Oprydning |
| P7 | Haptik er koncentreret i to filer | Uafklaret |

---

## P1. Der er ingen primærknap

`IronLogButtons.kt` indeholder `IronLogSecondaryButton` (8 kaldesteder) og
`IronLogNeutralExtendedFab` (3). **Der er ingen primær-pendant.** Appens vigtigste kontrol
— den fyldte knap man trykker på for at gemme, aktivere, fortsætte, afslutte — er 16
uafhængige `Button(`-kald.

Konsekvenserne er målbare:

```
                                    højde                    shape  colors
AiExportScreen.kt:489               SecondaryActionHeight      ·       ·
AiExportScreen.kt:843               PrimaryActionHeight        ·       ·
AiExportScreen.kt:968               PrimaryActionHeight        y       ·
AiExportScreen.kt:1199              PrimaryActionHeight        y       y
EditExerciseScreen.kt:169           — INGEN                    ·       ·
CopyHistoryBottomSheet.kt:249       — INGEN                    ·       y
MuscleTargetEditorSheet.kt:297      SecondaryActionHeight      ·       ·
QuickExercisePickerSheet.kt:315     PrimaryActionHeight        ·       y
WorkoutSessionComponents.kt:1220    SecondaryActionHeight      ·       ·
WorkoutSessionComponents.kt:1432    PrimaryActionHeight        y       ·
WorkoutSessionComponents.kt:1529    PrimaryActionHeight        ·       y
WorkoutSessionComponents.kt:1569    SecondaryActionHeight      y       ·
WorkoutSessionComponents.kt:2348    PrimaryActionHeight        y       ·
CustomProgressionBottomSheet.kt:330 SecondaryActionHeight      y       ·
ProgramBuilderScreen.kt:2088        SecondaryActionHeight      y       ·
TrainingProgramListScreen.kt:646    PrimaryActionHeight        y       ·
```

- **Én knap har slet ingen højde** (`CopyHistoryBottomSheet:249`) og falder tilbage på
  Material3's ~40dp i stedet for appens `PrimaryActionHeight`. Det er under det 48dp-mål
  resten af appen sigter efter, og det er efter tunge sæt hvor finmotorikken er dårligst.

  > **Rettelse til denne audit:** tabellen ovenfor sagde oprindeligt at *to* knapper manglede
  > højde. Det var forkert. Optællings-scriptet læste kun 14 linjer frem fra `Button(`, og
  > `EditExerciseScreen:169` har sin `.height(PrimaryActionHeight)` på linje 183 — én linje
  > uden for vinduet. Fejlen ændrer fundets omfang, ikke dets retning.
- **`shape` sættes 8 gange og udelades 8 gange.** Halvdelen af appens primærknapper har
  altså Material-standardformen, den anden halvdel `shapes.medium`.
- **Seks fyldte knapper bruger `SecondaryActionHeight`.** De to begreber er blandet sammen:
  højden siger "sekundær", fyldet siger "primær".

Bemærk asymmetrien: den *sekundære* knap blev centraliseret (og fik sin kontrast rettet i
H2-#15), mens den primære — den der trykkes oftere — blev ladt tilbage.

Efterprøv med:
`grep -rn "^\s*Button($" --include=*.kt app/src/main/.../ui/screens`

## P2. Loading vises på tre måder

| Behandling | Skærme |
|---|---|
| `ExerciseListSkeleton` | ExerciseLibraryScreen |
| `CircularProgressIndicator` | EditExercise, WorkoutCalendar, WorkoutSessionComponents, ProgramBuilder, TrainingProgramList |
| `LinearProgressIndicator` | AiExport, Analytics, WorkoutCalendarComponents |

Skeleton-mønsteret er det eneste af de tre der bevarer layoutet, så indholdet ikke hopper
når det lander — og det er brugt på **én** skærm. `Skeleton.kt` indeholder allerede
`SkeletonBox`, så byggeklodserne til at gøre det samme andre steder findes.

Det er ikke givet at skeleton er rigtigt overalt: en spinner er passende for en kort,
blokerende handling (gem, aktivér), mens skeleton hører til liste-indhold der loades. Men
fordelingen ovenfor følger ikke den skelnen — den følger hvem der skrev skærmen.

## P3. Tom-tilstand er centraliseret og omgås alligevel

`EmptyStateCompact` bruges 4 steder i **2 filer**: `ExerciseLibraryScreen` (×3) og
`CopyHistoryBottomSheet` (×1).

> **Rettelse til denne audit:** her stod oprindeligt at der var "mindst 5" håndrullede
> tom-tilstande. Ved gennemlæsning er **tre af dem falske positiver** — mit grep matchede på
> `isEmpty()` og fangede tekst der stod i nærheden:
>
> - `ProgramBuilderScreen:982` er en **valideringsfejl** ("Add at least one training day") i
>   `error`-farve, ikke en tom tilstand.
> - `ProgramBuilderScreen:1570` er en **fallback-beskrivelse i en dialog** når motoren ikke
>   har en topvægt at skalere fra.
> - `WorkoutCalendarComponents:240` er en **sektionsoverskrift**; `isEmpty()` tre linjer over
>   er et `return@forEach`.
>
> Ægte tom-tilstande: **to**.

- `ProgramBuilderScreen.kt:2503` — `Text("Add exercises to see planned volume.")` centreret i
  en 120dp-boks. En bar `Text` uden ikon eller overskrift-tier. **Ægte kandidat.**
- `AiExportScreen.kt:595` — `"No exercises selected — click Add exercise to pick"`, inline i
  en `FlowRow` hvor chippene ellers står. Ægte tom tilstand, men **ikke** en kandidat til
  `EmptyStateCompact`: den er en centreret `Column` med 24dp lodret luft, og det ville se
  forkert ud midt i en chip-flow. Komponentens egen dokumentation afviser eksplicit at lave
  en "inline"-variant ("An 'inline' tier would have been a Text with an icon in front"), så
  den eksisterende linje følger allerede den beslutning. Lades urørt.

Det var fundet bag `75cd482 "Tell the library which kind of empty it is, and offer the way
out"`; rettelsen blev lavet i biblioteket og ikke båret videre til builderen.

## P4. Tyve `AlertDialog(` uden fælles komponent

Ni filer, ingen delt wrapper. **Tretten af de tyve har præcis samme form:** titel der
slutter på `?`, brødtekst, bekræftelse som `TextButton` i `error`-farve, annuller som
`TextButton`.

```
Discard Changes?          Delete Exercise?        Reset Volume Targets?
Workout already exists    Delete exercise?        Discard note?
Discard survey?           Delete Day?             Delete Exercise
Overwrite custom …?       Delete Program?         Save changes to …?
```

**Én afviger:** `WorkoutSessionComponents.kt:1508` — ADVANCE-dialogen — bruger en fyldt
`Button` som bekræftelse hvor de nitten andre bruger `TextButton`. Det er den ene dialog i
appen der ikke er destruktiv men fremadrettet, så afvigelsen er muligvis bevidst. Den er
bare ikke skrevet ned nogen steder, så den næste der rører den kan ikke vide det.

## P5. To måder at melde en fejl

To parallelle mekanismer, delt efter skærm og ikke efter fejltype:

| Fil | `showSnackbar` | `errorMessage` |
|---|---|---|
| AiExportScreen / -ViewModel | 4 | 6 |
| AnalyticsScreen / -ViewModel | 1 | 5 |
| EditExerciseScreen / -ViewModel | 1 | 6 |
| WorkoutSessionViewModel | 0 | 11 |
| WorkoutCalendarScreen | 4 | 0 |
| ProgramBuilderScreen | 2 | 0 |
| TrainingProgramListScreen | 1 | 0 |

> **Rettelse til denne audit — P5 var forkert diagnosticeret.** Tabellen ovenfor tæller to
> ting der ikke er alternativer til hinanden. Ved at læse kaldestederne i stedet for at tælle
> dem:
>
> - **`errorMessage` er tilstand** — en fejl der varer ved (indlæsning fejlede, feltet er
>   ugyldigt). Den skal overleve en rekomposition.
> - **`showSnackbar` fra en event-strøm er engangs** — "Prompt copied", "Exercise deleted ·
>   Undo", "Saved". At genafspille dem efter en rotation ville være *forkert*.
>
> De to er altså en rigtig arbejdsdeling, ikke drift. Min oprindelige påstand om at
> `WorkoutCalendarScreen` og `ProgramBuilderScreen` "ikke har errorMessage" var også forkert:
> `WorkoutSessionViewModel` har den, og sætter den seks steder.
>
> **Men optællingen skjulte en langt værre fejl end den jeg beskrev.**

### Det virkelige fund: elleve tavse fejlveje

`errorMessage` blev **skrevet af to ViewModels og læst af ingen skærm.**

`WorkoutSessionViewModel` sætter den seks steder og eksponerer den via `UiMetaSnapshot`:

```
2044, 2060  "Copy failed: …"
2523        "Failed to create session: …"
3059        "Swap failed: …"
3454        "Failed to save workout: …"
3485        "No app available to export training data."
```

`WorkoutCalendarScreen` — den skærm der renderer loggen — læste den aldrig. **At afslutte en
træning kunne fejle uden at sige noget.**

`AiExportViewModel` har samme hul på fem veje (prompt-generering, CSV-eksport, ingen app til
at modtage filen).

Det er nøjagtig det mønster kodebasen allerede har dokumenteret én gang, i `AnalyticsScreen`:
*"isLoading was set by the ViewModel and read by nothing, so the screen sat on empty
placeholders with no sign that anything was happening."* Samme fejl, anden variabel, to
skærme.

**Rettelse:** begge ViewModels har fået `clearError()`, og begge skærme læser nu feltet i en
`LaunchedEffect` og viser det som en `SnackbarDuration.Long` — samme varighed som
`dbSyncError` allerede brugte, og af samme grund: beskeden siger at arbejde **ikke** blev
gemt, og skal overleve et blik.

## P6. Døde og unødigt offentlige komponenter

**Reelt døde** (én forekomst i hele kilden = deres egen erklæring):

- `BrandSelectorField` (`BrandSelectorField.kt:50`). Filens anden komponent,
  `MenuScrimOverlay`, er i brug 2 steder — så filen kan ikke bare slettes.
- `SkeletonText` (`Skeleton.kt`).

**Offentlige, men kun brugt i deres egen fil** — burde være `private`:
`NumpadButton`, `IndustrialStepperButton`, `MetaBadge`, `SkeletonBox`.

Bemærk at "0 brug uden for egen fil" IKKE er det samme som død. De fire ovenfor er levende
interne hjælpere; kun de to første er faktisk ubrugte. Den skelnen kostede et ekstra
opslag og er værd at gentage næste gang nogen tæller.

## P7. Haptik er koncentreret

49 `performHapticFeedback` i alt, men fordelingen er skæv:

```
ProgramBuilderScreen        15      ExerciseLibraryScreen        2
WorkoutSessionComponents    12      EditExerciseScreen           2
MuscleTargetEditorSheet      5      CustomProgressionBottomSheet 1
TrainingProgramListScreen    3      WorkoutSessionScreen         1
WorkoutCalendarScreen        3      QuickExercisePickerSheet     1
AiExportScreen               3
```

To filer står for 27 af 49. Om de resterende skærme mangler haptik eller bare har færre
haptik-værdige handlinger kan ikke afgøres ved at tælle — det kræver en gennemgang af
hvilke handlinger der er destruktive eller bekræftende.

**Gennemgangen, og hvad den gav:** den ene handling i appen der *altid* betyder "ja, gør det
uigenkaldelige" er bekræftelsen i en confirm-dialog. Efter P4 findes den ét sted. To af de
femten kaldesteder gav haptik (volumen-nulstillingen og gem-på-aktivt-program); tretten
committede eller slettede i tavshed.

**Rettelse:** haptikken ligger nu i `IronLogConfirmDialog`, og de to kaldesteders egne kald
er fjernet så de ikke fyrer dobbelt.

**Bevidst IKKE gjort:** det samme i `IronLogPrimaryButton`. Den komponent bærer også "Close",
"Done" og "Apply", som ikke committer noget. En vibration på hver fyldt knap gør signalet til
baggrundsstøj. Fordelingen ovenfor er derfor stadig skæv, og det er den rigtige tilstand —
`ProgramBuilderScreen` har 15 kald fordi den har femten steppere og gitterceller, ikke fordi
de andre skærme mangler noget.

---

## Mønstre der ikke findes i appen

Bekræftet fraværende ved søgning i hele `ui/`:

- **Pull-to-refresh** — 0 forekomster. Alt genindlæses via Flows, så det er formentlig et
  bevidst fravalg og ikke et hul. Nævnt for fuldstændighedens skyld.
- **`TooltipBox`** — 0. Flere ikon-kun-knapper har `contentDescription` (105 i alt) men
  ingen synlig forklaring for en seende bruger.

Til stede og i brug: `SwipeToDismiss` (14), `AnimatedVisibility` (15), `semantics` (34).

## Hvad der IKKE er undersøgt her

- Om farverne er konsistente. Det blev auditeret separat 2026-08-09/10, se
  `docs/ui-audit-2.md`.
- Afstande og typografi mod tokens. Kræver `ui-measure`-skillen mod screenshots, ikke
  en optælling i kilden.
- Om de tre loading-behandlinger faktisk ser forskellige ud på enheden. Kun kaldene er
  talt.

---

## Status 2026-08-10

| # | Afgørelse | Status |
|---|---|---|
| P1 | Ret | **Rettet** — `IronLogPrimaryButton`, 16 kaldesteder migreret, 0 rå `Button(` tilbage |
| P3 | Ret | **Rettet** for den ene ægte kandidat; `AiExportScreen` lades urørt, se ovenfor |
| P6 | Ret | **Rettet** — 2 døde slettet, 4 gjort `private`; ingen døde komponenter tilbage |
| P4 | Ret | **Rettet** — `IronLogConfirmDialog`, 15 af 20 migreret; de 5 tilbage har felt, liste eller prosa |
| P5 | Ret | **Rettet** — men fundet var et andet end det beskrevne: 11 fejlveje var tavse |
| P7 | Ret | **Rettet** — haptik i confirm-komponenten; primærknappen bevidst undtaget |
| P2 | Ret | **Halvt** — `LoadingArea` samler de fire spinnere; skeleton-konvertering afventer en måling |

Ikke verificeret på enhed. P1 ændrer formen på 6-7 primærknapper fra Material3's pilleform
til `shapes.medium` (8dp) — det er en synlig ændring der bør ses på et screenshot før den
kaldes færdig.

## Om denne audits egne fejl

Fem fund var forkerte eller ufuldstændige, og alle fem havde samme årsag: et grep der blev
talt frem for læst.

| Hvor | Fejlen |
|---|---|
| P1 | "to knapper uden højde" — der var én; scriptet læste 14 linjer frem |
| P2 | `WorkoutCalendarComponents` talt som loading — det er en determinat volumen-bjælke |
| P2 | `EditExerciseScreen:217` overset — grep tog kun første træf per fil |
| P3 | "mindst 5 tom-tilstande" — tre var valideringsfejl, dialog-tekst og en sektionsoverskrift |
| P5 | "to måder at melde fejl" — de to er tilstand vs engangs-event, hvilket er korrekt; den ægte fejl var at ingen læste tilstanden |

Optællinger i denne kodebase skal læses igennem inden de bliver til fund. Fire af de fem
gjorde fundet mindre; den femte (P5) skjulte et fund der var langt værre.

---

# Runde 2 — hvad runde 1 ikke ledte efter

Spørgsmålet "følger appen så ALLE UI-mønstre?" efter at P1-P7 var rettet. Svaret er nej.
Tre gab mere, og alle tre var synlige i den allerførste optælling runde 1 kørte — tallene blev
printet og aldrig fulgt op. Runde 1 svarede på det spørgsmål den selv stillede, som var
smallere end spørgsmålet ovenfor.

| # | Fund | Alvor |
|---|---|---|
| P8 | Sekundærknappen har P1's fejl, urettet | Samme som P1 |
| P9 | 20 bottom sheets, ingen fælles komponent | Synligt |
| P10 | 9 rå `Card` mod 14 `IndustrialSectionCard` | Ulæst |

## P8. Sekundærknappen har præcis P1's problem

`IronLogSecondaryButton` findes og bruges 7 steder. Ved siden af den står **11 rå
`OutlinedButton`**. Alle har en højde — men `shape` sættes på 5 og udelades på 6, så seks
sekundærknapper er Material3's pilleform ved siden af de andres 8dp. Nøjagtig den forskel P1
rettede for den fyldte knap.

```
AiExportScreen:493               SecondaryActionHeight   shape ·
AiExportScreen:1214              PrimaryActionHeight     shape y
MuscleTargetEditorSheet:280      SecondaryActionHeight   shape ·
WorkoutSessionComponents:1176    SecondaryActionHeight   shape ·
WorkoutSessionComponents:1188    SecondaryActionHeight   shape ·
WorkoutSessionComponents:1224    SecondaryActionHeight   shape ·
WorkoutSessionComponents:1547    SecondaryActionHeight   shape y
WorkoutSessionComponents:1895    PrimaryActionHeight     shape y
WorkoutSessionComponents:2331    SecondaryActionHeight   shape y
CustomProgressionBottomSheet:322 SecondaryActionHeight   shape y
ProgramBuilderScreen:2055        SecondaryActionHeight   shape y
```

> **Rettelse til P8 — diagnosen var forkert.** Overskriften siger at sekundærknappen bliver
> omgået. Det gør den ikke. Ved at læse de elleve i stedet for at tælle dem:
>
> **Syv af dem er "Cancel", "Close" eller "Keep existing" ved siden af en primærknap**, og de
> er rene M3-outlined *med vilje*. `IronLogSecondaryButton` bærer en tonal
> `primaryContainer`-flade og en `primary`-kant — rigtig emfase, til en sekundær **handling**.
> Havde jeg migreret annuller-knapperne dertil, var "Cancel" blevet **stærkere** end "Save".
> Det ville have vendt parret om.
>
> Der findes altså en **tredje tier**, svagere end begge de andre, og den havde ingen
> komponent. Det er derfor de elleve var skrevet i hånden — ikke fordi nogen omgik noget.

**Rettelse:** ny `IronLogTertiaryButton` — almindelig outlined, `height`- og
`shape`-parametre, content-slot, og åbne `border`/`colors` fordi tre kaldesteder legitimt
afviger: et destruktivt "Clear Note" i `error`, en neutral `outlineVariant`-annuller, og
ADVANCE-knappen der er outlined netop for ikke at konkurrere med DONE.

Alle elleve er migreret. Ingen af dem skiftede farve; fire skiftede form fra Material3's
pille til 8dp, hvilket var hele fundet.

Efter P1 og P8 har alle tre knap-tiers én implementering hver:

| Tier | Komponent | Kaldesteder |
|---|---|---|
| Primær (fyldt) | `IronLogPrimaryButton` | 16 |
| Sekundær (tonal + primary-kant) | `IronLogSecondaryButton` | 7 |
| Tertiær (almindelig outlined) | `IronLogTertiaryButton` | 11 |

Rå `Button(` og `OutlinedButton(` i skærmlaget: **0**. `TextButton` (19) og `IconButton` (19)
er egne ting og hører ikke til her.

## P9. Tyve bottom sheets uden fælles komponent

Ingen husets pendant til `ModalBottomSheet`. Luk-affordancen — N2, dokumenteret i
`CopyHistoryBottomSheet` som *"explicit, tappable close affordance. The scrim and the grab
handle still dismiss the sheet; this is the third way out"* — nåede nogle ark og ikke andre:

```
AiExportScreen                4 ark   1 Close-ikon
ProgramBuilderScreen          4 ark   3 Close-ikoner
ExerciseLibraryScreen         3 ark   3
WorkoutSessionComponents      2 ark   2
EditExerciseScreen            1 ark   0
MuscleTargetEditorSheet       1 ark   0
CustomProgressionBottomSheet  1 ark   0
```

Samme mønster som P3: beslutningen blev truffet ét sted og ikke båret videre. Tre filer med
ark har ingen luk-knap overhovedet.

## P10. Ni rå `Card`

Mod 14 `IndustrialSectionCard`. **Ikke læst igennem** — og efter runde 1's fem
optællingsfejl skrives det ikke ned som et fund før nogen har set på hvad de ni faktisk er.
En `Card` i en liste er ikke nødvendigvis en sektionsflade.

---

## P9 — status: rettet

Fundet krympede tre gange undervejs.

**Luk-knapperne driver ikke.** Alle otte eksisterende har `contentDescription = "Close"` og
`onSurfaceVariant`. `ProgramBuilderScreen:2448` så ud til at mangle beskrivelsen — den står
som positionelt argument, ikke navngivet.

**Et ark med "Cancel" i bunden skal ikke også have et X i toppen.** To luk-affordancer er
ikke dobbelt så klart; det er et spørgsmål om hvilken der er den rigtige. 15 af 20 havde
præcis én.

**To af de fem "manglende" var falske positiver** — min klammebalance blev narret af klammer
i kommentarer og skar arkene over før luk-knappen.

Ægte gab: **tre** ark hvor scrim og trækhåndtag var de eneste udgange — Full AI Prompt,
Brand-vælgeren og øvelses-optionsarket. Alle tre har nu `IronLogSheetHeader(onClose) { title }`,
hvor titlen er en slot fordi arkene legitimt bruger forskellige typografiske idiomer.

Alle 20 ark har nu en eksplicit udgang.

### Sidefund: en komponent der skyggede for sig selv

`EditExerciseScreen` havde en **lokal kopi af `MenuScrimOverlay`** nested inde i
skærm-composablen. Den skyggede for filens egen import, så kaldet ramte den lokale og den
delte komponent havde nul rigtige brugere.

Det gør P6's begrundelse forkert: der stod at `BrandSelectorField.kt` ikke kunne slettes helt
fordi `MenuScrimOverlay` "bruges 2 steder". De to var importen og et kald der ramte den
lokale kopi. Den lokale er slettet; importen gør nu sit arbejde.

---

## P10 — status: 7 af 9 rettet

De ni rå `Card(` er to forskellige ting.

### Syv identiske diagramkort

I `AnalyticsScreen.kt`, skrevet ud syv gange byte for byte:

```kotlin
Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, CardHairline),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
)
```

Samlet i en privat `AnalyticsCard`, som nu **delegerer til `IndustrialSectionCard`**.

De afveg fra husets kort på præcis to ting: `shapes.medium` (8dp) og flade, mod husets
`shapes.large` (12dp) med 1dp skygge. **Brugerens afgørelse 2026-08-11: det var drift, ikke
en beslutning.** Diagrammerne sidder nu på samme flade som resten af appens kort.

Kaldestedernes egen `Column(Modifier.padding(16.dp))` er fjernet, fordi husets kort allerede
padder sit indhold (16dp vandret, 12dp lodret). Uden det ville paddingen være dobbelt. Den
lodrette luft går altså fra 16 til 12 — en følgevirkning af at bruge husets kort, ikke et
selvstændigt valg.

`AnalyticsCard` består som navngivet wrapper frem for syv direkte kald, fordi diagrammerne
ikke sender en titel: de tegner deres egen overskrift inde i `content`, med undertekster og
signaturforklaringer som den delte titel-slot ikke kan udtrykke.

**Ikke verificeret på enhed.** Det er den mest synlige ændring i hele auditen — hjørner og
skygge på hvert diagram.

### To valgbare listerækker — ikke rørt

`AiExportScreen:775` og `AnalyticsScreen:1623`. Ikke sektionsflader, men **den samme
listerække skrevet to gange**: 6dp form, 64dp højde, 10/8dp padding, `bodySmall` med
Bold-når-valgt, samme kantlogik. De afviger i callbacken og i indikatoren — afkrydsning
(multi-select) mod prik (single-select).

Det er en ægte dublet, men et andet mønster: en delt listerække på tværs af to skærme, ikke
et kort. Indikator-forskellen kan være en slot, men forskellen mellem multi- og single-select
kan også være mere end det.

**Brugerens afgørelse 2026-08-11: nej, de deles ikke.** Lukket — ikke et åbent punkt.

---

# Runde 3 — bruges mønstrene rigtigt? (2026-08-11)

Runde 1-2 spurgte om mønstrene FINDES. Denne runde spørger om de ANVENDES korrekt og
konsekvent — inklusive drift siden 10/8. Greps er læst igennem, ikke talt; kontrast er målt
med `ui-measure`. Intet er rettet — til triage.

| # | Fund | Alvor |
|---|---|---|
| P11 | `BackupScreen` lå uden for ALLE sweeps — rå knapper, rå dialog, rå spinner | Systemisk |
| P12 | Scaffoldens to dialoger (nav/) missede P4-migreringen | Vedligehold |
| P13 | Survey-arket har LX22-fejlklassen: guard via `onDismissRequest`, intet veto | **Korrekthed** |
| P14 | `CustomProgressionBottomSheet` har slet ingen dirty-guard | Korrekthed |
| P15 | Kort-kicker: TextBlue og primary blandet for samme rolle — 4 mod 8 steder | Konsistens |
| P16 | `containerColor = surface` sat på 17 af 20 ark, redundant efter token-fixet | Oprydning |

## P11. Sweepenes scope var `ui/screens/` — appen har UI udenfor

`data/backup/BackupScreen.kt` er en fuld skærm og blev aldrig ramt af P1/P2/P4/P8:

- Rå `Button(` (:92) og `OutlinedButton(` (:97) med håndskrevne caps-Bold-labels — så
  runde 2's påstand "Rå `Button(` og `OutlinedButton(` i skærmlaget: **0**" var
  scope-betinget sand og reelt falsk. Samme fejlklasse som runde 1's egne fem: en
  optælling hvis afgrænsning ikke blev læst.
- `AlertDialog` (:60, "Replace all data?") er NØJAGTIG confirm-formen — destruktiv,
  error-farvet RESTORE — dvs. P4-kandidat nr. 21.
- Bar centreret `CircularProgressIndicator` (:103) hvor `LoadingArea` findes (P2).
- Stilstøj: fuldt kvalificerede `androidx.compose.ui.text.font.FontWeight` m.fl.

`nav/IronLogScaffold.kt` har samme status (se P12). Lektie til fremtidige sweeps: mønster-
audits skal dække `ui/`, `nav/` OG `data/backup/`.

## P12. Scaffoldens to dialoger missede P4

`IronLogScaffold.kt:170` "Edit finished session?" og `:190` "Delete this workout?" er begge
den rene confirm-form (titel-?, brødtekst, TextButton-par, sidstnævnte med error-farvet
bekræftelse). Migreringskandidater: hhv. `destructive = false` og `destructive = true`.
Delete-dialogens "Delete"-label er i øvrigt mixed case hvor komponentens konvention er caps.
Ingen af dem giver haptik ved bekræftelse — P7's begrundelse for at samle det i komponenten.

## P13. Survey-arket kan strande usynligt — LX22's fejlklasse, uopdaget

`PostWorkoutSurveyDialog` (WorkoutSessionComponents:2187) guarder via
`onDismissRequest = { showCancelDialog = true }` og har INTET `confirmValueChange`-veto.
M3-arket skjuler SIG SELV før `onDismissRequest` kaldes ved scrim/swipe, så:

1. Løfteren scrim-tapper efter sidste sæt → arket glider ned → "Discard survey?" står
   over et allerede væk ark.
2. "KEEP EDITING" har intet at beholde → appen står med et usynligt "åbent" ark.

Det er præcis den tilstand der blev SET på telefonen 2026-08-11 med muskelmål-editoren
(krævede force-stop). De to andre redigerende ark fik vetoet; survey-arket — det der står
mellem løfteren og et gemt workout — blev ikke fundet dengang fordi LX-runden kun så på
de ark der kunne åbnes uden at afslutte en session. Rettelsen er kendt og lille:
samme veto-mønster som `MuscleTargetEditorSheet:139`.

## P14. Progression-editoren smider ændringer væk uden at spørge

`CustomProgressionBottomSheet:142`: `onDismissRequest = onDismiss` — ingen guard
overhovedet. Arket er en editor med lokal dirty-tilstand (`strategy`), Cancel/Apply i
footeren; et scrim-tap kasserer alt i tavshed. De to søster-editorer har veto-guarden, så
konventionen er etableret og dette er driften fra den. (Bevidst mod-argument: strategien er
få felter og hurtigt gen-indtastet — ejerens kald om guarden er umagen værd.)

## P15. Kort-kickeren har to farver for én rolle

Rollen "kicker over et sektionskort" (labelSmall + Bold + `letterSpacing = 1.sp`):

| Farve | Steder |
|---|---|
| `TextBlue` | 4 — SESSION REPORT, e1RM-kortet, Periodization (alle WSC) + (H2-#4-migreringen) |
| `colorScheme.primary` | 8 — WSC Status ×2, ProgramBuilder ×4, Analytics ×1, AiExport ×1 |

MÅLT: dette er IKKE en WCAG-fejl. H2-#4's ~4,4:1 gjaldt primary på BACKGROUND; på
kort-SURFACE består primary med 5,17:1 (lys) / 4,73:1 (mørk). Men TextBlue måler
8,72:1 / 9,65:1 samme sted, og rollen har nu to farver afgjort af hvem der skrev kortet —
inklusive to farver INDEN FOR samme when-blok i samme fil (Periodization=TextBlue,
Status=primary, 70 linjer imellem). Én af dem skal være reglen; margen taler for TextBlue.

## P16. Redundant `containerColor` på 17 af 20 ark

Efter cc6f082 (surfaceContainer-tokens sat i begge skemaer) er `containerColor =
MaterialTheme.colorScheme.surface` overflødig — M3-defaulten lander samme sted. 17 ark
bærer argumentet, 3 gør ikke, og begge varianter ser nu ens ud. Vælg én: fjern alle 17
(mindst kode, tokens ejer beslutningen) eller tilføj de 3. Ren oprydning, nul pixel-ændring.

## Småfund (under tærsklen for egne numre)

- Rå `fontSize =` i skærmlaget: 2 (AiExport:1040 13sp, ProgramBuilder:1770 10sp) — K13.
- Rå `.height(48.dp)`: 2 (ProgramBuilder:1725, Scaffold:639) hvor `SecondaryActionHeight`
  findes som token.
- Spinnere inde i knapper (EditExercise:185, ProgramBuilder:496) er LEGITIME — inline
  gem-tilstand er ikke `LoadingArea`s job. Kun BackupScreens (P11) er en ægte kandidat.

## Verificeret i orden i denne runde

- Knap-tiers: 0 rå `Button`/`OutlinedButton` i `ui/` + `nav/` (kun P11's fil udenfor).
- De 5 AlertDialogs fra P4's undtagelsesliste er stadig præcis undtagelserne (felt, liste,
  prosa, ADVANCE-afvigelsen har sin P4-note i koden).
- `IronLogSheetHeader`-dækningen fra P9 holder — ingen nye ark uden exit siden.
- SignalOrange direkte i AnalyticsScreen:1074 er stress-SERIEN på diagrammet — præcis den
  ene brug K12-beslutningen forbeholdt orange. Ikke drift.
- Haptik-konventionen (LongPress = commit, TextHandleMove = let tryk) er fulgt på de nye
  kaldesteder fra LX-runderne.

## Runde 3 — status (samme dag, ejerens ord: "Kan du klare alle i et hug?")

| # | Status |
|---|---|
| P13 | **Rettet** — unconditional `confirmValueChange`-veto på survey-arket (at forlade det afbryder afslutningen af en træning, så spørgsmålet er berettiget også uden svar) |
| P14 | **Rettet** — dirty-gated veto + "Discard changes?"-dialog på progression-editoren; Cancel ruter gennem samme guard som scrim |
| P11 | **Rettet** — BackupScreen: `IronLogPrimaryButton`/`IronLogTertiaryButton`, `IronLogConfirmDialog` (appens mest destruktive bekræftelse har nu også komponentens haptik), `LoadingArea`, FQN-støj væk |
| P12 | **Rettet** — begge scaffold-dialoger på `IronLogConfirmDialog`; Edit er `destructive = false`, Delete fik caps-label |
| P15 | **Rettet, og fundet krympede ved læsning** — 7 steder til TextBlue (WSC Status ×2, builderens Block Type / WEEK N PREVIEW / FOLLOWS BLOCK / FIXED SCHEME, AiExports feltlabels). `AnalyticsScreen:1672` var IKKE en kicker men en mono-datatæller — lades stå. Runde 3-tabellens "8" var en optælling, ikke en læsning |
| P16 | **Rettet, og diagnosen var forkert** — argumentet er IKKE redundant: M3-arkets default er `surfaceContainerLow` = `#FAFAFB` i lys, surface er `#FFFFFF`. De 17 eksplicitte er altså korrekte; fejlen var det ENE ark uden (Full AI Prompt, `AiExportScreen:340`) — nu tilføjet. "17 af 20" var også galt talt: CopyHistorys argument stod bare 5 linjer nede bag en kommentar. Endnu to grep-læsnings-lektioner |
| Småfund | 13sp-preview normaliseret til `bodySmall`. De to `.height(48.dp)` og builderens 10sp-superscript LADES STÅ efter læsning: 48dp er platformens touch-målsgulv (ikke action-højde-tokenet — et navn til det ville duplikere `SecondaryActionHeight`s værdi), og en `SpanStyle`-superscript kan ikke bære en token |

Verifikation: 470 tests + assembleDebug grønne. Veto-mønstret er tidligere enheds-
verificeret på to søster-ark; survey-arkets kan først ses ved næste ægte session-
afslutning. Synligt til eyeball næste gang skærmene er fremme: kickerne i builderens
sheet (Block Type/WEEK N PREVIEW nu TextBlue) og BackupScreens nye knapper.

---

# Runde 4 — lagene ingen runde har set på (2026-08-12)

Runde 1-3 dækkede knapper, dialoger, ark, kort, tom-tilstande, loading og farveroller.
Denne runde går efter det, de tre aldrig åbnede: **inputfelter, dividers, snackbars,
tastaturhåndtering, formatering og lokalitet.** Alt læst i koden, ikke talt. Intet rettet.

| # | Fund | Alvor |
|---|---|---|
| P17 | To ark med søgefelt mangler `imePadding` — tastaturet dækker pickerens bekræft-knap | **Brugbarhed** |
| P20 | 9 dividers modsiger en SKREVET beslutning om at 0,5 dp er sub-pixel her | Konsistens |
| P21 | 27 `uppercase()` uden `Locale` — inkl. den jeg selv lagde i primærknappen i dag | Korrekthed (i18n) |
| P19 | `BackupScreen`s snackbar er Short — også når en gendannelse fejler | Brugbarhed |
| P18 | Snackbar-handlingslabels: "Undo" og "UNDO" 30 linjer fra hinanden i samme fil | Kosmetik |
| P22 | Fortegnet kg-delta formateres inline 3× mens `Formatters.kt` har søskende-funktionen | Vedligehold |
| P23 | 29 dialog-flag i `remember`, 7 i `rememberSaveable`, ingen orienteringslås | Robusthed |

## P17. Tastaturet dækker den knap arket findes for

`QuickExercisePickerSheet`: søgefelt (:140) og bekræft-knappen "Add N Exercises" (:316)
sidder i SAMME kolonne, som har `navigationBarsPadding()` og **ikke** `imePadding()`.
Skriver man i søgefeltet, ligger tastaturet oven på knappen — i det ark hvis eneste formål
er at vælge og bekræfte. `AnalyticsScreen:1734` har samme mangel (søgefelt, ingen ime).

Præcedensen er etableret tre steder, med begrundelse i koden:
`WorkoutSessionComponents:975` *"footer lifts above soft-keyboard"*, `EditExerciseScreen`
(A#8, to steder), `AiExportScreen:853`. Igen mønstret fra P3/P9: beslutningen blev truffet
og ikke båret videre.

## P20. En skrevet beslutning der aldrig blev udbredt

`ProgramBuilderScreen:659` siger det ligeud:

> *"1dp, not 0.5dp: a half-dp line is sub-pixel on this device and antialiases into the
> background, so it renders fainter than the token says."*

Otte dividers følger den. **Ni gør ikke** — heriblandt `IronLogRows.kt:208` og `:317`,
altså den DELTE rækkekomponent, som tegner appens hyppigste streg. Resultatet er at
den fælles komponent renderer svagere end de håndskrevne omkring den.

De fem `HorizontalDivider()` uden argument er IKKE drift: M3's default er 1 dp, så de
ligger allerede på den rigtige side. Tre af dem er menu-separatorer, hvor M3's egen
default netop er den rigtige.

## P21. `uppercase()` uden Locale — og jeg lavede selv den vigtigste

27 kaldesteder bruger `uppercase()` uden argument; tre bruger `uppercase(Locale.ENGLISH/US)`
og har altså allerede fanget problemet. På et tyrkisk locale bliver `i` til `İ`, så
"Intensification" renderer "İNTENSİFİCATİON" — appens tekster er engelske, men
`uppercase()` retter sig efter TELEFONENS locale, ikke tekstens.

**Det mest brugte af de 27 skrev jeg selv i dag:** `IronLogButtons.kt:121`,
`text = text.uppercase()` i `IronLogPrimaryButton`s tekst-overload. Den er nu det centrale
sted hvor appens primære knaplabels versaliseres — altså gik fundet fra 27 spredte til
1 fælles + 26 spredte i samme omgang som centraliseringen. Rettelsen er ét argument.

## P19. Backup-skærmens kvittering forsvinder for hurtigt

`BackupScreen:56` viser `uiState.message` uden `duration`, dvs. Short (~4 s). Beskeden
dækker BÅDE "Backup saved" og fejl fra gendannelse — og appens etablerede regel for
fejl der siger at arbejde ikke blev gemt er Long, dokumenteret ved `dbSyncError`:
*"this says work was NOT saved, and it must outlast a glance."* En mislykket gendannelse
er den strengeste udgave af netop det.

## P18. To stavemåder af den samme handling

`WorkoutCalendarScreen:175` `actionLabel = "Undo"` og `:203` `actionLabel = "UNDO"` —
samme fil, 28 linjer imellem, samme handling. Resten af appen bruger sætningsform
("Try again", "Clear filters", "Create exercise"), så flertallet peger på "Undo".

## P22. Formatteren findes; tre steder skriver den forfra

`Formatters.kt` indeholder `formatSignedRpeDev` — præcis samme opgave for RPE. Det
fortegnede kg-delta skrives i stedet ud i hånden tre steder i `WorkoutSessionComponents`
(:1745, :1815, :1857), og de tre er ikke ens: den ene udleder fortegnet i en separat
`when`, den anden bruger `if (>= 0) "+" else "−"`, den tredje hardcoder `"+"` fordi
kaldestedet allerede har filtreret på positive. En `formatSignedKg()` ved siden af
søskendefunktionen ville samle dem — og gøre det umuligt at glemme "−" til fordel for
et ASCII-minus, hvilket er den fejl formen inviterer til.

## P23. Dialoger overlever ikke en rotation

29 `var showX by remember` mod 7 `rememberSaveable`, og manifestet har **hverken
`screenOrientation` eller `configChanges`** — så rotation genskaber aktiviteten og
lukker enhver åben dialog. Det gælder også de discard-guards, runde 3 lige har indført:
roterer man mens "Discard changes?" står, forsvinder spørgsmålet, mens arket bliver.
Ingen data går tabt (guarden holder stadig arket), men brugeren får et ubesvaret spørgsmål
til at forsvinde. Samme mekanisme rammer ved procesdød, hvilket er det realistiske
tilfælde på en telefon der ligger i lommen mellem sæt.

## Efterprøvet og fundet i orden

- **Tekstfelter**: `IronLogTextField` bruges konsekvent — **0 rå `OutlinedTextField`** i
  skærmlaget. Komponentens bevidste fravalg af en `shape`-parameter holder stadig.
- **Topbarer**: 0 rå `TopAppBar`; alle otte skærme + scaffolden går gennem
  `CompactIndustrialTopBar`.
- **Ikoner**: 0 `IconButton` uden `contentDescription`.
- **Chips**: alle går gennem M3's chip-API'er med `ChipColors.kt` som fælles farvekilde.
- **Snackbar-varigheder** (bortset fra P19): fejl er Long, kvitteringer Short, og
  `ProgramBuilderScreen:329` vælger endda dynamisk ud fra om der er en Undo-handling.

## Runde 4 — status (samme dag, ejerens ord: "Fix alle")

| # | Status |
|---|---|
| P17 | **Rettet** — `imePadding()` på pickerens ydre kolonne (samme kolonne som søgefelt OG bekræft-knap) og på Analytics-arkets kolonne |
| P20 | **Rettet** — alle ni 0,5 dp hævet til 1 dp. Reglen viste sig at stå **to** steder: builderens kommentar OG `DividerHairline`s doc i `Theme.kt`, sidstnævnte i fed. Dokumenteret to gange, brudt ni. De fem argumentløse `HorizontalDivider()` er urørte — M3's default ER 1 dp |
| P21 | **Rettet** — 27 → 0 bare `uppercase()`; alle er nu `uppercase(Locale.ENGLISH)`, med importen tilføjet i otte filer. Begrundelsen står ved `IronLogPrimaryButton`, hvor jeg selv indførte den vigtigste af dem tidligere samme dag |
| P19 | **Rettet** — `SnackbarDuration.Long` på backup/gendan-kanalen |
| P18 | **Rettet** — "UNDO" → "Undo" |
| P22 | **Rettet** — `formatSignedKg()` ved siden af `formatSignedRpeDev` i `Formatters.kt`; tre inline-kopier erstattet. Bemærk at den tredje hardcodede `"+"` — den nye funktion udleder fortegnet, så et negativt tal i den liste ikke længere kan rendere som positivt |
| P23 | **Rettet med en grænse, ikke en fejemaskine** — 23 dialog/ark-flag til `rememberSaveable`, 6 popup-menuer bevidst ladt på `remember`, og reglen skrevet ved `IronLogScaffold`: *et flag der holder et SPØRGSMÅL eller en editor overlever, en transient menu gør ikke*. To `notesText`-felter blev konverteret MED deres flag: en discard-guard der overlever rotationen mens teksten den vogter nulstilles, ville være værre end den fejl den retter |

Verifikation: 470 tests + assembleDebug grønne (én mellemliggende fejl: `formatSignedKg`
manglede importen — fanget af compileren, rettet). Installeret på enheden.

**Ikke set på skærmen endnu:** P17's tastatur-adfærd, som er den eneste af de syv man kan
se virke. Telefonen stod låst da bygget landede, og en låst telefon driver jeg ikke.
Prøven er: åbn øvelses-pickeren, skriv i søgefeltet, og se at "Add N Exercises" stadig er
synlig over tastaturet.

---

# Runde 5 — de sidste ulæste lag (2026-08-12)

Efter runde 4 var input, dividers, snackbars, ime, formatering og lokalitet dækket.
Tilbage stod: **form-tokens, ikonskala, elevation, og tilgængelighed ud over
`contentDescription`.** Læst i koden; elevation målt. Intet rettet.

| # | Fund | Alvor |
|---|---|---|
| P24 | Appens egne klikbare ikoner har INGEN label — runde 4's "0 ikoner uden beskrivelse" var scope-betinget | **Tilgængelighed** |
| P26 | Ark-footere bruger to forskellige elevationsmekanismer; den ene tonerer fladen blå | Konsistens |
| P25 | Numpadens `⌫` er en rå glyf som eneste label | Tilgængelighed |
| P27 | `RoundedCornerShape(6.dp)` 8 steder — en radius uden for skalaen 4/8/12 | Konsistens |
| P28 | Otte forskellige ikonstørrelser uden dokumenteret skala | Kosmetik |

## P24. De knapper skærmlæseren ikke kan navngive

`IndustrialStepperButton` — `+`/`−` i muskelmål-editoren og i programbyggeren —
renderer `Icon(icon, null, ...)` som **eneste** indhold i en klikbar `Surface(onClick)`.
`contentDescription = null` er korrekt for et dekorativt ikon ved siden af tekst; her er
der ingen tekst. TalkBack annoncerer altså "knap" uden at sige hvilken.

**Og det afslører en fejl i runde 4's egen frikendelse.** Der står: *"Ikoner: 0 `IconButton`
uden `contentDescription`."* Det er sandt — og utilstrækkeligt, fordi appens egne
interaktive ikoner ikke ER `IconButton`, de er `Surface(onClick)` med et `Icon` indeni.
Samme fejlklasse som P11 (sweepet dækkede `ui/screens/`, ikke appen): en optælling hvis
afgrænsning ikke blev læst. Tredje gang samme familie af fejl i denne audit.

Det gælder også `RepeatablePressBox`-varianten, altså netop de steppere hvis hold-at-trykke
-adfærd allerede står i CLAUDE.md regel 21.

## P26. To slags højde, og den ene farver fladen

Fire ark/skærme har en footer-bar. Tre bruger `shadowElevation = 8.dp`
(`EditExerciseScreen:165`, `CustomProgressionBottomSheet:373`, `ProgramBuilderScreen:2187`).
`PostSessionFlashScreen:1524` bruger **`tonalElevation = 4.dp`** — en anden mekanisme, ikke
en anden værdi.

MÅLT: `tonalElevation` toner fladen med `surfaceTint` (= primary). Ved 4 dp lander M3 på
ca. 9 % alpha:

| Tema | Ren surface | Session-rapportens footer | Forskel |
|---|---|---|---|
| Lys | `#FFFFFF` | `#EBF1FD` (blålig) | 1,13:1 |
| Mørk | `#1A1A1A` | `#1D232E` (blålig) | 1,10:1 |

Så den ene footer er blåtonet OG uden skygge, mens de tre andre er rene og kaster skygge.
Det er præcis den fælde `ui-measure`-skillen allerede advarer om — *"measuring the numpad
against `surface` while `tonalElevation` was tinting it: a token value is not a rendered
value"*. Her er den ikke en målefejl, men et designvalg truffet to gange forskelligt.

## P25. Én tast af tolv taler ikke

Numpadens taster er selvbeskrivende tekst — cifre, `+2.5`, `NEXT`, `DONE` — på nær
`⌫`, hvor glyffen selv ER labelen. Skærmlæsere udtaler U+232B uensartet (nogle siger
"slet baglæns", nogle springer den over). Den skal have `contentDescription = "Backspace"`.

Bemærk at decimaltasten er i orden: når decimaler er slået fra, er den både tom og
`enabled = false` — ikke en usynlig, klikbar tast.

## P27. En hjørneradius uden for skalaen

`IronLogShapes` er 4/8/12 dp. Otte kaldesteder i fem filer bruger `RoundedCornerShape(6.dp)`
— en værdi der ikke findes i skalaen og aldrig er begrundet. Fire af dem er i
`WorkoutSessionComponents`. Dertil fire literaler der **duplikerer** tokens ordret
(`RoundedCornerShape(8.dp)` ×2 = `shapes.medium`, `RoundedCornerShape(4.dp)` ×2 =
`shapes.small`); de følger ikke med hvis skalaen ændres.

`RoundedCornerShape(50)` (pille) ×10 er ikke drift — der findes intet pille-token, og
formen er bevidst (LX11's datopille, chips, status-chips).

## P28. Otte ikonstørrelser

18 dp (38 steder), 20 dp (23), 24 dp (9), 16 dp (9), 14 dp (8), 12 dp (4), 28 dp (3),
22 dp (2). De 48 dp er berøringsmål, ikke ikoner. Der er en de facto-skala — 18 dominerer,
16/20/24 er de almindelige naboer — men 22 dp optræder to gange og 12 dp fire, uden at
noget siger hvornår hvad gælder. Laveste alvor på listen; nævnt fordi en skala man ikke
kan slå op, er en skala der driver videre.

## Efterprøvet og fundet i orden

- **Sæt-toggle'ens semantik** er forbilledlig: `role = Role.Button`, kontekstuel
  `contentDescription` ("Log set" / "Unlog set" / "Delete set N") OG `stateDescription`
  ("Logged" / "Not logged"). Appens vigtigste kontrol er den bedst annoncerede.
- **Pluralis** håndteres eksplicit syv steder i UI-laget ("1 set" vs "N sets",
  "1 Exercise" vs "N Exercises"). Kun `AiReportEngine` skriver "1 sets" — og dens læser
  er en sprogmodel, ikke et menneske.
- **Udfold/sammenfold** annoncerer sin tilstand (`"Collapse"` / `"Expand"`).
- **Animationsvarigheder**: 150 ms seks steder, 300 ms ét. Ikke drift.
- **Berøringsmål**: stepperne er 48 dp selv om den visuelle knap er mindre — kommentaren
  i koden siger det udtrykkeligt.

## Runde 5 — status (samme dag, ejerens ord: "Fix dem alle")

| # | Status |
|---|---|
| P24 | **Rettet** — `IndustrialStepperButton` tager nu en PÅKRÆVET `label`, sat fra stepper-kortets egen etiket ("Increase Reps" / "Decrease Backoffs"). Begge varianter, også `RepeatablePressBox`, som får `role = Role.Button` med |
| P25 | **Rettet** — `contentLabel = "Backspace"` på `⌫`. Parameteren er nullable og bruges af netop den ene tast; de elleve andre er selvbeskrivende tekst og sender ingenting |
| P26 | **Rettet** — session-rapportens footer til `shadowElevation = 8.dp` som appens tre andre. Den var `tonalElevation`, altså en anden mekanisme: målt gav den `#EBF1FD` (lyst) / `#1D232E` (mørkt) mod tre rene footere, plus ingen skygge |
| P27 | **Rettet ved at navngive, ikke ved at flytte pixels** — `IronLogCompactShape` (6 dp) i `Theme.kt` med begrundelsen; de otte kaldesteder peger på den. De fire literaler der duplikerede tokens (`8.dp`×2, `4.dp`×2) peger nu på `shapes.medium` / `shapes.small`. Nul visuel ændring |
| P28 | **Rettet minimalt** — de to 22 dp er de eneste ægte afvigere: bundnavigationen til 24 dp (M3's egen `NavigationBarItem`-størrelse), builderens rækkeikon til 20 dp (dens naboer). Der blev IKKE opfundet et ikonstørrelses-token: `ui-measure`-skillen advarer eksplicit mod tokens uden forbrugere, og `IronLogCellValue` er husets egen præcedens for netop den fejl |

**Sidefund undervejs:** `IndustrialStepperCard`s etiket var stadig `colorScheme.primary` —
en **P15-rest**. Runde 3 flyttede syv kickers til `TextBlue`, men søgte i `ui/screens/`, og
denne bor i `ui/components/`. Fjerde forekomst af samme scope-fejl i denne audit; rettet med.

### Logo-flisen (brugerrapporteret: "i mørk tilstand ser det mærkeligt ud")

Diagnosen holdt i pixels. I mørkt tema stod der **tre blå inden for 40 dp**: flisen på
`SteelBlue` #2563EB (**3,37:1** mod fladen — en mat klods), accentbjælken 4 dp derfra på
primary #3B82F6 (4,73:1), og underteksten på TextBlue #93C5FD (9,65:1). I lyst tema er
flise og bjælke SAMME farve, så uoverensstemmelsen fandtes kun i mørk.

Årsagen var en rigtig observation med forkert håndtag: kommentaren låste ÉN blå fordi hvid
på mørk primary kun måler 3,68:1 — sandt om teksten, men at låse containeren gjorde
containeren til den afvigende. Et logo behøver ikke én hex på tværs af temaer; det behøver
én IDENTITET. Flisen inverterer nu som M3 inverterer en container: mørk flade/hvid glyf i
lyst, lys flade/mørk glyf i mørkt. Glyffen går fra 5,17:1 til **9,65:1**.

Verificeret på enheden i mørkt tema — probet: flise `#93C5FD`, bjælke `#3B82F6`, flade
`#1A1A1A`. Tema genskabt til lyst, som det blev fundet.

### P17 endelig verificeret på enheden

Den udestående prøve fra runde 4 er kørt i Analytics-arket (skrivefri vej; pickeren kan
ikke nås på en færdig session, som kun tilbyder "Add Notes"). Søgefelt fokuseret, "leg"
skrevet: indholdet stopper rent over tastaturet, feltet er synligt, resultaterne filtreres.
Lukket via X uden at ændre ejerens valg.

---

# Runde 6 — dæmpning, tastatur og lister (2026-08-12)

Denne runde gik efter tastatur-handlinger, datoformater, pladsholdertekst, listenøgler,
modifier-rækkefølge og alpha-brug. **To af de seks kandidater forsvandt ved læsning** — se
nederst. Tre blev til fund, og det første er det alvorligste i hele denne audit.

| # | Fund | Alvor |
|---|---|---|
| P29 | Målvægten — tallet løfteren læser for at vide hvad der skal på stangen — er appens svageste tekst: **1,94:1** | **Kritisk (WCAG + brug)** |
| P31 | Tre Analytics-tekster dæmper `onSurfaceVariant` en gang til: 4,33:1 / 4,03:1 | Tilgængelighed |
| P30 | To omdøb-dialoger; den ene kan afsluttes fra tastaturet, den anden ikke | Konsistens |

## P29. Den faintest tekst i appen er det vigtigste tal på skærmen

`SwipeAdjustCell`s pladsholder er ikke dekoration. `showPlaceholder` er sand når feltet er
tomt OG der findes en `targetValue` — altså viser cellen **den programmerede målvægt, de
programmerede reps eller den programmerede RPE**. Det er tallet man læser for at vide hvad
der skal på stangen, i et træningscenter, under træthed, ofte på en telefon på en bænk.

Det blev tegnet med `onSurface` ved alpha **0,3**:

| | Log-cellen (var) | Builder-cellen (var) | Krav |
|---|---|---|---|
| Lys | **1,94:1** | 2,55:1 | 4,5:1 |
| Mørk | **2,57:1** | — | 4,5:1 |

Ingen storskrift-undtagelse gælder: `IronLogCellValue` er 20 sp, under WCAG's 24 sp-grænse,
og pladsholderen bruger endda `FontWeight.Normal`.

To skærme viser samme begreb med hver sin opskrift — `onSurface`@0,3 mod
`onSurfaceVariant`@0,5. **Rettet** med ét delt token, `PlaceholderAlpha = 0.60f` på
`onSurface`, målt på begge skærmes flader: 4,68:1 / 6,41:1 (log) og 4,52:1 / 5,92:1
(builder). Vægtforskellen (Normal mod Bold) bliver — kodens egen kommentar sagde altid at
den skulle bære skelnen *sammen med* alfaen, ikke i stedet for; nu er den nødt til det.

## P31. At dæmpe den farve der allerede er dæmpningen

Tre steder i Analytics sætter `onSurfaceVariant.copy(alpha = 0.7f)` på ægte tekst — en
KPI-underetiket, en diagramsignatur ("│ target ▲▼ vs last rotation") og "no data"-badgen.
Målt **4,33:1** lyst / **4,03:1** mørkt ved 11 sp: under gulvet.

`onSurfaceVariant` ER M3's sekundærtekst-rolle; at dæmpe den igen er at gøre det samme to
gange. **Rettet** ved at fjerne alfaen: 10,31:1 / 6,86:1, og hierarkiet er intakt, fordi
trinnet under primærtekst stadig er onSurfaceVariant mod onSurface.

## P30. Samme handling, to opførsler

`TrainingProgramListScreen`s "Rename Program" åbner med feltet fokuseret og gemmer på
tastaturets bekræft-tast, med en kommentar der forklarer at dialogen skal kunne afsluttes
enhåndigt uden at flytte tommelen. `ProgramBuilderScreen`s "Rename Day" — samme gestus, samme
slags objekt — havde hverken fokus eller `imeAction`. **Rettet** efter søsterens mønster,
inklusive at SAVE-knappen og tastaturtasten nu kalder præcis samme lambda.

Det er i øvrigt de eneste to `keyboardOptions` i hele skærmlaget; søgefelterne filtrerer
mens man skriver og har intet at "sende", så standarden er rigtig der.

## To kandidater der forsvandt ved læsning

- **Listenøgler.** Seks `items(` så nøgleløse ud i grep. Fem havde `key =` på NÆSTE linje —
  mit vindue var for smalt. De tre ægte er `MuscleGroup.entries` ×2 (fast enum, rækkefølgen
  ændrer sig aldrig) og en skrivebeskyttet noteliste. Ingen fejl. **Femte gang i denne audit
  at læsning slår optælling** — og første gang det fjernede fundet helt.
- **Pladsholder-ordforråd.** "—" ×7, "no data" ×2, "N/A" ×2 så ud som drift. Læst: "—" er
  *"denne værdi findes ikke"* (dokumenteret i koden: *"A zero delta and an absent comparison
  are different facts"*), "no data" er *"denne øvelse har ingen historik"*, og "N/A" står kun
  i `AiReportEngine`, hvis læser er en sprogmodel. Tre begreber, tre ord. Ikke drift.

## Efterprøvet og fundet i orden

- **Modifier-rækkefølge**: 0 steder med `.padding()` før `.clickable()` — ingen døde
  trykzoner langs kanten af en række.
- **Deaktiveret tilstand**: fire steder, alle `alpha = 0.38f`, altså M3's egen værdi. Den ene
  tier der ALDRIG drev.
- **Datoformater**: syv mønstre, men hvert sit formål (fuld dato i vælgere, "EEE, MMM d" som
  LX3's fælles form, kompakte varianter på diagramakser, ISO i eksportfilnavne).
- **`EmptyStates`' ikon** ved alpha 0,5 måler 2,63:1 mod 3:1-kravet — men det er
  `contentDescription = null` og dekorativt pr. WCAG 1.4.11, med titlen som bærer af
  betydningen. Lades stå; se noten til ejeren.

---

# Runde 7 — brugerens egne strenge (2026-08-12)

Alle tidligere runder så på appens egne tekster. Denne ser på de strenge **brugeren selv
skriver** — øvelsesnavne, programnavne — som ingen længdegrænse i appen kontrollerer.

| # | Fund | Alvor |
|---|---|---|
| P32 | Øvelses-pickeren lader et brugernavngivet øvelsesnavn vokse rækken uden grænse | Layout |
| P34 | Programnavnet som sektionsoverskrift i skabelon-arket: ingen grænse, og en P15-rest | Layout + konsistens |
| ~~P33~~ | ~~`RowTitle` uden `overflow`~~ — **FALSK POSITIV**, se nedenfor | — |

## P32. Den tredje picker

`QuickExercisePickerSheet:362` tegner `exercise.name` i en `weight(1f)`-kolonne uden
`maxLines` og uden `overflow`. Appens to ANDRE øvelses-pickere (AI-eksport og analytics)
sætter begge `maxLines = 2, overflow = Ellipsis`. Navnene er brugerens egne — "Iso-Lateral
High Row", "Bench Press (Speed)", "Diverging Seated Row" — så længden er ikke bundet af noget
appen bestemmer, og rækken kan vokse ubegrænset midt i en liste med `heightIn(min = 56.dp)`.
**Rettet** til samme grænse som søstrene.

## P34. Et programnavn brugt som overskrift

`WorkoutCalendarComponents:251` sætter `program.name.uppercase()` som sektionsoverskrift over
hvert programs dage i skabelon-arket — uden `maxLines`. Versalisering gør strengen bredere
endnu. **Rettet** til én linje med ellipse.

Samme linje bar `colorScheme.primary` på en labelSmall+Bold-overskrift, altså **femte
P15-rest**. De fire foregående blev fundet fordi de lå i `ui/screens/`; denne og
`IndustrialStepper`s lå uden for det sweep. Rettet med.

## P33 var min fejl, og compileren fangede den

Jeg noterede `RowTitle(text = …, maxLines = 2)` i `TrainingProgramListScreen` som "maxLines
uden overflow → Clip". **Forkert:** `RowTitle` er husets rækkekomponent og sætter selv
`overflow = TextOverflow.Ellipsis` internt (`IronLogRows.kt:357`). Mit grep så `maxLines` på
kaldstedet og antog en rå `Text`.

Fejlen kostede intet, fordi `overflow` ikke er en parameter på `RowTitle` og
Kotlin-compileren afviste den med det samme. Men den er **sjette gang i denne audit** at et
grep-resultat ikke holdt til at blive læst — og første gang fejlen var min egen tilføjelse
frem for en fejllæsning af eksisterende kode. Mønsteret er nu så konsistent at det fortjener
at stå som regel: *et kaldsted der ligner et rå Compose-kald kan være en husets komponent
med defaults; slå komponenten op før du kalder dens kaldsted mangelfuldt.*

---

## P35 — regression fra min egen knap-ændring (rapporteret fra telefonen, 2026-08-12)

Ejeren: *"Custom progression sheets knap 'apply strategy' er skåret i bunden.. som om
teksten ikke kan være på knappen"*.

Den kunne den heller ikke. `IronLogPrimaryButton`s tekst-overload — som jeg indførte samme dag
— versaliserer labelen OG lægger 0,5 sp bogstavafstand på. "Apply Strategy" → "APPLY STRATEGY"
med tracking er bredere end den plads en `weight(1f)`-knap har i en to-knaps-footer. Teksten
ombrød til to linjer, og fordi knappen har FAST højde (`SecondaryActionHeight`, 48 dp) blev
anden linje klippet i stedet for at gøre knappen højere.

Det er værd at notere hvorfor det ikke blev fanget: knappen blev enhedsverificeret samme dag,
men på de kaldsteder jeg kunne nå uden at skrive i ejerens data — DONE, ADD 1 EXERCISE, PLAN
WORKOUT. Alle korte. Den længste label i appen sad bag to niveauer af programbyggeren.

**Rettet i komponenten, ikke på kaldstedet.** Presset kommer fra overloadens egne valg
(versalisering + tracking), så det er overloadens ansvar at absorbere det; ellers skal hvert
kaldsted kende sin egen labels renderede bredde. Samme opskrift som bundnavigationens
labels, der ramte det samme først: `maxLines = 1`, `softWrap = false`,
`overflow = Visible`, `autoSize = TextAutoSize.StepBased(11.sp .. labelLarge)`. En for lang
label krymper nu i stedet for at ombryde, med 11 sp som gulv.

Verificeret på enheden i selve arket: "APPLY STRATEGY" står på én linje ved siden af CANCEL.

---

# Runde 8 — fast plads mod voksende tekst (2026-08-12)

P35 var den fjerde forekomst af én fejlklasse: LX16 (muskelstriben), LX17 (datostriben),
P35 (knaplabelen) og nu denne runde. Hver gang blev den fundet fordi nogen så den. Så i
stedet for at vente på den femte blev enheden sat til **font_scale 1.30** og skærmene
gennemgået systematisk — nøjagtig den metode der fandt LX16.

Det tog tre skærmbilleder at finde tre fund. Alle tre har samme form: **det element der
bærer skærmens vigtigste oplysning er det ene der er begrænset til én linje.**

| # | Hvor | Hvad forsvandt ved 1.30 |
|---|---|---|
| P36a | Byggerens periodiserings-række | "INT · W…" — **ugenummeret**, som rækken findes for |
| P36b | Byggerens "Planned Volume"-række | "Planned" — ordet *Volume* klippet UDEN ellipse |
| P36c | Analytics' Coach's Corner | "PROGRESSING ON HIGH VO…" — **selve dommen** |

## P36a. En prioritering ingen traf

Rækken er `Icon + "INT · Wk 2" [weight(1f)] + Icon + "RPE 8.5 · Vol 105%" [ingen weight]`.
Uden `weight` tager RPE-teksten sin fulde intrinsiske bredde, så den vægtede nabo absorberer
HELE underskuddet. Layoutet sagde altså: blokken og ugen må skrumpe til ingenting, RPE og
volumen må aldrig skrumpe.

Det er vendt om på årsag og virkning: `weekConfig` udledes AF `blockType` og `weekInBlock`.
Layoutet smed forudsætningen væk for at bevare det, den medfører.

**Rettet:** begge tekster må nu fylde to linjer, og RPE-teksten fik `weight(1f, fill = false)`
så den giver efter sammen med sin nabo i stedet for at være den ene tekst i rækken der aldrig
viger. Rækken har `heightIn(min = ...)` og må altså vokse — at lade den gøre det respekterer
den skriftstørrelse brugeren har valgt frem for at bruge den op.

## P36b. Den ægte version af P33

`maxLines = 1` uden `overflow` → `TextOverflow.Clip`. "Planned Volume" blev til **"Planned"**
— en label der ser komplet ud og betyder noget andet, uden noget tegn på at et ord mangler.

Det er præcis det mønster jeg rapporterede forkert som P33 i runde 7. Der var kaldstedet
`RowTitle`, en husets komponent der sætter ellipse selv. Her er det en rå `Text`, og så
bider den. Samme grep, to steder, ét ægte fund — hvilket er argumentet for at læse frem for
at tælle, sagt fra begge sider.

## P36c. Dommen var det eneste der ikke måtte fylde

Coach's Corner: overskriften (`stripText`) var `maxLines = 1`, mens forklaringen under den
(`verdict.detail`) ombrød frit. Ved 1.30 stod der "PROGRESSING ON HIGH VO…" over fire
komfortable linjer forklaring på den ting, overskriften ikke fik lov at sige færdig.

**Rettet** til to linjer. Verificeret på enheden: "PROGRESSING ON HIGH VOLUME" står nu helt.

## Efterprøvet ved 1.30 og fundet i orden

- **Log-skærmen** holder: muskelstriben scroller med fulde tal (LX16), datostribens celler
  er brede nok (LX17), øvelsesnavne ellipsiserer korrekt, "Jump to Today" passer.
- **Bundnavigationen** krymper sine labels som designet (`TextAutoSize`).
- **Analytics' KPI-trio** ombryder "vs baseline" til anden linje uden at overlappe — den
  `weight`-baserede tredeling fra en tidligere runde gør præcis sit arbejde.
- **Ved 1.0** er alle tre rettelser usynlige: `maxLines = 2` tager først plads når teksten
  har brug for den.

Skriftskalaen er sat tilbage til 1.0, som den blev fundet.

---

# Runde 9 — to enhedstilstande mere (2026-08-12)

Runde 8's metode gentaget på de næste to tilstande appen ikke kontrollerer.

## Landskab: kan ikke nås via adb på denne enhed

Manifestet sætter hverken `screenOrientation` eller `configChanges`, så appen KAN roteres, og
auto-rotate er slået til på telefonen — landskab er altså nåeligt i virkelig brug. Men det
kan ikke fremtvinges herfra: `settings put system user_rotation 1` nulstilles af MIUI inden
for sekunder, og `wm set-user-rotation` findes ikke på denne Android-version.

**Uafprøvet, ikke frikendt.** Ført på ejerens liste; det tager ti sekunder at dreje telefonen
og se efter, og det er den eneste vej.

## Smal skærm (320 dp): holder

Density sat til 540, altså 1080/540×160 = **320 dp bred** — den klassiske minimumsbredde og
en god stedfortræder for en lille telefon. Byggeren holder helt: periodiseringsrækken,
"Planned Volume", rotationslængden og bundnavigationen ombryder alle pænt.

Værd at bemærke: **det er runde 8's P36-rettelser der bærer det.** De blev fundet og målt ved
font_scale 1.30 og løser 320 dp uden at være rørt igen. Det er signalet på at rettelsen var
strukturel (lad rækken vokse) frem for tunet til én tilstand.

## Hændelse: jeg gemte brugerens program ved et uheld

Ved density 540 flød layoutet om, og FAB'en "SAVE PROGRAM" flyttede ind på den koordinat jeg
havde målt til LOG-fanen ved density 440. Trykket landede på gem.

**Hvad der skete med data: intet.** Der var ikke redigeret noget — kun navigeret og set på —
så gemmet skrev programmet tilbage som det allerede var. Efterprøvet mod billeder fra
tidligere samme dag: "5 days · 29 exercises", uændret; alle seks programmers dag- og
øvelsestal uændrede; byggerens fem dage med 6/6/6/5 øvelser uændrede; "73 sets · 2 off"
uændret; "Last trained 1d ago" uændret.

**Lektien er ny og skal stå:** memory-reglen siger at koordinater bliver forældede når noget
*scroller*. Den dækker ikke dette. **Et skift af density eller font_scale ombryder HELE
layoutet**, så hver eneste koordinat fra før skiftet peger et andet sted hen — inklusive
koordinater til bundnavigationen, som ellers er det mest stabile på skærmen. Regel: efter
enhver ændring af en display-indstilling er ALLE tidligere koordinater ugyldige; tag et nyt
skærmbillede før det næste tryk, uden undtagelse.

Density og rotation er sat tilbage til det fundne (440, auto-rotate til).
