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
