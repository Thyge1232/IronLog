# implementation_log — postsessionsheet-metrics

## [2026-08-14] - Implementering: `postsessionsheet-metrics` (#PR-06)

- **Handoff-fil:** **INGEN.** Specen er `docs/product-review/2026-08-14-product-review.md` (PR-06)
  plus en PLAN godkendt af ejeren i sessionen. Det er en afvigelse fra pipelinen — dette ID kom
  fra produktreviewet, ikke fra en `ux-review`-runde, så der findes hverken acceptkriterier i en
  handoff eller en `review-evidence.md`-post for det. **Revieweren bør skrive dem, hvis ID'et skal
  igennem QA.**
- **Status:** `IMPLEMENTED` — bygget og unit-testet. **Ikke set på enheden.**
- **Severity:** Medium
- **Problem:** Appen har ingen planlagt backup, ingen påmindelse og ingen aldersadvarsel.
  `SettingsScreen.kt:170` farver kun rødt når `lastBackupAt` er `null`; har man taget én backup
  for et år siden, står datoen grå. 2026-08-12 overlevede 7.799 sæt kun fordi ejeren tilfældigt
  havde eksporteret ni minutter før (CLAUDE.md regel 3b).
- **Tilvalgt løsning:** En linje øverst i post-session-arkets bundbjælke: alderstekst til venstre,
  `BACK UP` (`TextButton`, `TextBlue`, 8,72:1 lyst / 9,65:1 mørkt) til højre. Fire trin på dage
  siden sidste backup: skjult under 14, `onSurfaceVariant` 14-29, `SignalRole.WARNING` 30-89,
  `SignalRole.DANGER` 90+ og "No backup taken" ved `null`. Knappen findes kun når linjen gør.

  **Runde 2 samme dag.** Første version var tekst uden handling — ejerens oprindelige valg. De
  omgjorde det efter at have set den på telefonen ("burde der ikke være en knap??"). Begrundelsen
  og de to fravalgte former står i `owner_decisions.md`. Navigationen kostede én parameter på
  `WorkoutCalendarScreen` og én linje i `TrainingProgramNavHost` — `Screen.Backup` er en
  søskende-destination, ikke en nested graph.
- **Fravalgte alternativer:**
  - **Ved siden af knapperne, som ejeren først bad om.** Der er ikke plads: `EXPORT CSV` og `Done`
    har hver `weight(1f)` og fylder rækken. Linjen ligger over dem i samme bundbjælke, med samme
    16dp indrykning. Forelagt ejeren i PLANen og ikke gjort indsigelse.
  - **Altid synlig, også under 14 dage.** Mit fravalg, ikke ejerens: "Last backup 2 days ago"
    efter hver session er en linje der ville overleve at blive slettet (regel 26).
  - **Et trykmål til backup-skærmen.** Fravalgt af ejeren — linjen må ikke kræve noget.
  - **En ny Flow-collector på `lastBackupAt` i ViewModel'ens `init`.** Regel 10: hver
    `WorkoutSessionViewModel`-test skulle så stubbe den, og en glemt stub fejler i en ANDEN
    testfil. Feltet er i stedet føjet til `UserPreferences`, som den eksisterende collector
    allerede læser. Ingen af de tre testfiler skulle røres.
  - **String resources.** Filen skriver alle sine strenge inline; at flytte to ud ville efterlade
    to konventioner i samme fil. Samme fravalg som analytics #A4.
- **Acceptkriterier adresseret:** PLANens fire trin, ordlyden adskilt fra `EXPORT CSV`, ingen
  handling, kontrast i begge temaer.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/data/repository/UserPreferencesRepository.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/BackupAgeTest.kt` (ny)
  - `app/src/test/java/com/example/mymenuapp/screenshots/BackupAgeLineScreenshotTest.kt` (ny)
  - `app/src/test/screenshots/backup-age-line-light.png`, `-dark.png` (nye goldens)
  - `docs/baseline.md`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` + `verifyRoborazziDebug` PASS.
  **702 tests, 0 fejl**, talt i `app/build/test-results/`. Kontrast målt med `ui-measure` mod
  `surface` i begge temaer,
  laveste 6,29:1 mod kravet på 4,5:1 for 11sp tekst:

  | Trin | Lyst (#FFFFFF) | Mørkt (#1A1A1A) |
  | --- | --- | --- |
  | DUE `onSurfaceVariant` | 10,31:1 | 6,86:1 |
  | OVERDUE amber-800/400 | 7,09:1 | 10,43:1 |
  | CRITICAL/NEVER red-800/400 | 8,31:1 | 6,29:1 |

- **Evidens:** `src/test/screenshots/backup-age-line-light.png` og `-dark.png` — alle fem trin
  (inkl. RECENT, som korrekt tegner ingenting) i begge temaer, optaget med
  `recordRoborazziDebug`. **Ikke enhedsevidens.**

  **Hvorfor der ikke er et device-screenshot, og hvorfor det ikke kan skaffes uden videre:**
  ejerens `last_backup_at` er `1786651744263` = 2026-08-13 22:09, altså under et døgn gammel. Den
  eneste tilstand deres telefon kan vise er `RECENT`, som er den der tegner ingenting — så en
  installation ville se ud præcis som en ødelagt feature. De to alternativer var at sænke
  tærsklerne i en midlertidig build, eller at skrive et falsk tidsstempel ind i deres DataStore.
  Det sidste er at redigere rigtige data for at kigge på en etiket; regel 20. Goldens koster
  ingen af delene og dækker alle trin på én gang.

  Sidegevinst ved at gøre den fotograferbar: `BackupAgeLine` læste uret **to gange** internt (én
  gang til trinnet, én gang til dagtallet). To aflæsninger der kan lande på hver sin side af
  midnat. `nowMillis` er nu en parameter med `System.currentTimeMillis()` som default.

  **`verifyDesign` er ikke i den påkrævede loop.** `testDebugUnitTest` alene sammenligner ingen
  goldens — se noten i `DesignSystemScreenshotTest`. `verifyRoborazziDebug` er kørt manuelt her og
  er grøn.
- **Resterende risiko:**
  - **Bundbjælken bliver ~19dp højere** når linjen vises. Ikke målt på enheden; på et lille
    display kan det skubbe indhold. Kun synligt fra dag 14.
  - **Tærsklerne er mine, ikke målte.** 14/30/90 dage er valgt som rimelige, ikke udledt af
    ejerens træningsfrekvens. Ét tal hvert sted hvis de skal flyttes.
  - **Linjen bruger `System.currentTimeMillis()` direkte** i composablen frem for den injicerede
    `TimeSource`. Klassifikationen er ren og testet med et fast `now`; kun aflæsningen af "nu" er
    utestet, og den kan ikke være forkert på en anden måde end uret selv.
- **Opfølgning:** Ejer-review af trinnene. REVIEW for screenshots i begge temaer på et af de tre
  synlige trin. Settings' egen aldersfarve (`SettingsScreen.kt:170`) er samme fund på en anden
  skærm og er **ikke** rørt.

---

## Runde 1 — syv af ti ID'er plus tre noter

Bygget mod `handoffs/postsessionsheet-metrics-handoff.md` v1.

**Build:** `./gradlew assembleDebug` PASS. `./gradlew testDebugUnitTest` PASS — **684 tests, 0
fejl**, talt i `app/build/test-results/testDebugUnitTest/*.xml`. Det er præcis
`docs/baseline.md`'s seneste linje (684, sammenfletningen 2026-08-13). Ingen tests tilføjet,
ingen brudt.

### Verificeret på enheden 21:29-21:30 — se `review-evidence.md`

Ejeren startede en session, afsluttede den og fotograferede alle otte tilstande. Syv af ti
ID'er er nu målt i pixels på den kørende app, ikke kun på tokens:

**PSM-01 lys 4,24 → 7,18:1. PSM-01 mørk 3,13 → 8,15:1.** PSM-04 2,53 → 7,54:1 og 2,26 →
6,80:1. PSM-08 5,17 → 8,98:1 og 4,73 → 9,56:1. PSM-07's øverste række 17,1dp → **0dp**.
PSM-09 og PSM-10 bekræftet ved øjet. Rapporten i mørkt tema er set for første gang og har
ingen tekst under 4,5:1.

**PSM-02, PSM-03 og PSM-05 er stadig ubeviste.** PSM-02 kan ikke enhedstestes — logikken er én
linje inde i en composable, og en Compose-UI-test ville kræve `connectedAndroidTest`, som ikke
må køres mod ejerens telefon (CLAUDE.md regel 3b) — og det tomme ark der findes, er
åbningstilstanden, ikke en ryddet tilstand. Den koster ét billede at lukke.

**Første forsøg blev afbrudt fordi den kørende app ikke var denne build.** Noget skrev oven i
installationen to minutter efter den; se `review-evidence.md` for beviset. Linjen
`All optional — a blank scale is saved as no reading.` fungerer som build-signatur på arket.

---

### PSM-01 — det valgte tal (BLOCKER)

Målt før: `primary` på `primaryContainer` = **4,24:1 lys, 3,13:1 mørk**. Mørk falder under AA.

`Theme.kt` manglede ét par i den blok der ellers findes netop til dette. Kommentaren ved
`SignalGreenOnTintLight` beskriver problemet ordret: rå signalfarve på sin egen tint fejler,
fordi forgrund og baggrund deler kulør. Fire signalroller fik deres on-tint-par dengang; den
blå markering fik aldrig sit. Tilføjet `SelectionBlueOnTint`:

| | Farve | Målt på fyldet |
| --- | --- | --- |
| Lys | blue-800 `#1E40AF` | **7,15:1** på `#DBEAFE` |
| Mørk | blue-200 `#BFDBFE` | **8,10:1** på `#1E3A5F` |

Begge rydder domænets 7:1, ikke bare WCAG's 4,5:1.

**Mørk følger ikke 400-reglen fra de fire andre.** De gælder 12 %-tints; `primaryContainer` i
mørkt tema er en massiv marineblå flade, ikke en tint, og blue-400 lander omkring 4:1 på den.
Det står i kommentaren ved tokenet.

**Hvad jeg ikke gjorde:** rettede `onPrimaryContainer` i det lyse skema. Det ville have været
den mest korrekte M3-rettelse — rollen findes præcis til dette, og den måler 5,49:1, altså
under 7:1. Men den bruges omkring 30 steder: nav-scaffold, chips, ProgramBuilder,
ExerciseLibrary, IronLogRows. Det er en egen runde med sine egne målinger, ikke et sidegevinst
i denne. Tilføjet i stedet et symbol med præcis ét kaldsted.

### PSM-02 — et tryk kunne ikke fortrydes (HIGH)

`onValueChange` er nu `(T?) -> Unit`, og en celle der allerede er valgt, sender `null` tilbage.
De tre kaldsteder tager imod uden ændring: `sleep`, `stress` og `rpe` er allerede `Int?`,
`Int?` og `Float?`, fordi #1-kommentaren fra en tidligere runde gjorde dem nullable netop for
at holde urørte skalaer ude af wellness-trenden. Den beskyttelse var uopnåelig efter første
tryk. **Ejerens at forkaste — se `owner_decisions.md`.**

### PSM-03 — ingen selection-semantik (HIGH)

`Modifier.clickable` → `Modifier.selectable(selected, role = Role.RadioButton)`, og hele
skalaen — begge bånd — pakket i `selectableGroup()`. Sektionslabelen markeret som `heading()`.

Gruppen spænder bevidst over begge bånd: halvtrinnene er flere værdier på samme skala, ikke en
anden kontrol, og en skærmlæser har ingen anden måde at få at vide at 8 og 8.5 udelukker
hinanden.

**Acceptkriteriet er ikke leveret ordret.** Handoffen skrev "Sleep Quality, 4 af 5, valgt". Jeg
har ikke lagt skalaens navn i hver celles `contentDescription` — det ville få TalkBack til at
sige "Sleep Quality" fjorten gange pr. ark. `heading()` løser samme problem billigere: man
navigerer på overskrift til skalaen og swiper så ind i dens muligheder. **Kan ikke lukkes uden
TalkBack tændt.**

### PSM-04 — cellekanter under grænsen (MEDIUM)

`outlineVariant` (2,53:1 / 2,26:1) → `ControlBorder` (**7,56:1 lys, 6,86:1 mørk**). Det er
tokenet hvis egen kommentar siger det findes til kontrolkanter, og `AiExportScreen` bruger det
allerede to steder.

Kraftigere end de 3:1 kravet lyder på. Det er med vilje: kanten er det eneste der siger at der
er fem separate mål, fordi det valgte fyld bidrager 1,22:1.

**Bemærk:** bodyweight-feltet ved siden af bruger stadig `outlineVariant`, så kontrollen og
feltet har nu forskellig kantvægt på samme ark. Feltet er ét mål med en label, ikke fem —
uden for denne runde, men det er en synlig forskel og skal nævnes frem for at opdages.

### PSM-05 — advarslen var sat som annotation (MEDIUM)

"N sets still incomplete" gik fra `labelMedium` i `onSurfaceVariant` — samme farve som "Poor"
og "Great", svagere end sektionslabelen over — til en WARNING-tonet Surface med
advarselsikon og `SignalAmberOnTint`: **6,46:1 lys, 8,44:1 mørk**, samme parring som den
kritiske skalacelle. Ikonet bærer meningen ved siden af ordene, så den aldrig hviler på farve
alene (S10).

**Ikke fotograferet, og kan ikke blive det** uden at efterlade ulogede sæt i ejerens data.

### PSM-06 — kort som overskrift over ingenting (MEDIUM)

`if (summary.totalCompletedSets == 0) { }` — en tom then-gren — lå *efter* at kortet havde
skrevet sin overskrift. `else if`-grenen krævede dertil både `heroName` og `heroDelta`, hvilket
er en anden vej til samme hovedløse kort: en allerførste session har ingen tidligere bedste at
blive målt mod.

Kortet afgøres nu før det åbnes. `isNonTestingPhase`, `heroName` og `heroDelta` er hejst ud, og
`IndustrialSectionCard` renderes kun når der er en sammenligning.

To ting det trak med sig:

- `primaryTitle` læste `activePeriodization.blockType` uden `?.` og hvilede på et smart cast fra
  `isNonTestingPhase`. Da `isNonTestingPhase` forlod lambdaen, forlod castet den også. Nu
  udledes `blockName` med `?.` og indgår i betingelsen — samme streng, ingen cast.
- `hero` og `delta` er non-null kopier taget i vagten. Et smart cast overlever ikke krydset ind
  i `IndustrialSectionCard`s lambda, som ikke er inline.

### PSM-08 — sektionslabelens farve (LOW)

`colorScheme.primary` (5,17:1 / 4,73:1) → `TextBlue` (**8,72:1 / 9,65:1**). Rapportskærmen
udskiftede præcis denne farve to gange, i H2-#4 og igen i P15; arket beholdt den begge gange.

### PSM-N1 — `navigationBarsPadding()` på arkets scrollende Column

Målt 23,6dp fri under CANCEL i ejerens billede, så intet klipper i dag. Tilføjet alligevel:
`PlannedVolumeSheet` klippede under navigationslinjen fra præcis denne konstruktion i sidste
runde, og `CustomProgressionBottomSheet.kt:386` har den.

### PSM-N2 — cellekroppen var duplikeret

De to bånd havde hver sin kopi under kommentaren "keep the two blocks in sync on any styling
change". Fire af denne rundes rettelser lander inde i den kopi. Udtrukket til
`SegmentedGridCell`, så der er ét sted at ændre.

`ControlBorder` læses i én lokal `val` før `drawBehind`, fordi det er en `@Composable` getter og
draw-lambdaen ikke er et composable scope.

### PSM-N3 — en begrundelse der var forkert

Kommentaren ved ADVANCE-knappen påberåbte sig WCAG's store-tekst-tier og et 3:1-gulv for
`titleMedium`. Temaets `titleMedium` er 16sp, ikke M3's 22, og undtagelsen begynder ved 18,66sp
i fed. Labelen skal rydde 4,5:1 og måler 5,17:1 / 4,73:1 — den består på det strenge gulv, så
der er intet fund. Men den gamle begrundelse ville have givet lov til 3:1 næste gang nogen
læste den. Kun kommentaren er ændret.

---

---

## De tre sidste — spurgt og besvaret 2026-08-13

Ejeren svarede på alle tre. Bygget bagefter; build og tests igen grønne, **684 tests, 0 fejl**.

### PSM-07 — tallene fik flugten (ejerens valg: "Tallene skal flugte")

LX26's `Spacer(weight(1f))` **over** værdiblokken er fjernet. Slækket falder nu udelukkende
under den, så begge fliser lægger label + 8dp + tal, og tallene deler grundlinje. Labels
beholder deres flugt — de var i forvejen pinnet til toppen, så LX26 mister kun den halvdel af
sin begrundelse der handlede om at fordele slæk jævnt.

**Den nederste række kommer ikke med, og det målte jeg før jeg rettede noget.** Isoleret på
ejerens billede: `4` står y 1127-1166, `-0.1` står y 1160-1201 — **12,7dp fra hinanden, i
modsat retning af den øverste række.** Retningen er hele pointen: i øverste række har den høje
flise (Volume) sit ekstra indhold *under* tallet, i nederste har den høje flise (RPE) en
statusrække *over* det. Samme regel flytter derfor det korte tals position op i begge rækker —
hvilket lukker den øverste og åbner den nederste.

Afledt dengang, **målt nu**: nederste række gik fra 12,0dp til **24,4dp** (`±0.0` y 1211-1252
mod `3` y 1144-1184 på `…-rapport-lys-top-efter-runde1.jpg`). Mit skøn på ~20dp var for
optimistisk — prisen er en fordobling, ikke halvanden gang. Øverste række gik til 0dp.

At lukke den nederste kræver at "On plan" flytter ned under tallet, og det vender en bevidst
læserækkefølge — dom først, så evidens. **Ikke min at vende. Det er et nyt spørgsmål til dig,
ikke en del af PSM-07.**

### PSM-09 — "RPE Match" (ejerens valg: flertallet)

`RpeStatusKpiBlock`s hårdkodede "RPE MATCH" → "RPE Match". Samme style, vægt og letterSpacing
som før; kun versalerne. De tre andre fliser er urørte.

### PSM-10 — sagt én gang for hele arket (ejerens valg)

Ny linje under "Feeds recovery trends and RPE suggestions.":

> All optional — a blank scale is saved as no reading.

`bodySmall` i `onSurfaceVariant`, altså ét trin under beskrivelsen over den, så den læses som
fodnote og ikke som en fjerde overskrift. Ordlyden låner #1-kommentarens eget sprog: et blankt
felt er en aflæsning der ikke blev taget, ikke et nul.

Bodyweight-feltets `placeholder = "Optional"` er urørt. Den er nu redundant i den tilstand hvor
feltet har fokus, men den skader ikke, og at fjerne den ville ikke ændre noget i hviletilstand
— som var hele fundet.

---

# Runde 2 — 2026-08-19

Handoff: `docs/postsessionsheet-metrics/handoffs/postsessionsheet-metrics-handoff.md` **version 2**.
**Én handoff, ikke alle i `docs/`** — skillens punkt 1 er tilsidesat af opgaven og af
`docs/agent-preamble.md` afsnit 7.

Skill: `.claude/skills/ui-builder/SKILL.md` **læst fra disk**, ikke kaldt via `Skill` (skills er
scoped til `repo/`, og et kald fra et worktree fejler med `Unknown skill`). Fravalgt:
`ux-review`, `ux-qa` (andre roller), `run-ironlog` (runden må ikke røre telefonen),
`training-product-review` (hele appen, ikke én skærm), `ui-measure` (**kan ikke køres her** — den
er en Python-fil, og der er hverken `python`, `python3`, `py`, node eller ImageMagick på denne
maskine; se kandidatfund 3).

Porte: `testDebugUnitTest`, `assembleDebug`, `verifyDesign` — **alle tre grønne**.
**Testtal: +12 tests, +2 suites.** Målt i begge retninger, ikke trukket fra: med de nye filer
flyttet ud af træet og `PostSessionFlashScreenshotTest`/`WorkoutSessionViewModelTest` sat tilbage
til `HEAD` gav `cleanTestDebugUnitTest testDebugUnitTest` **876 / 69 suites**; med runden inde
**888 / 71**, samme session, samme maskine, begge `results just now`.

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-11)

- **Status:** `IMPLEMENTED`
- **Severity:** BLOCKER
- **Problem:** Sammenligningskortet trykker det samme tal to gange. Blokdelta er
  `sessionMax − blockBest`, all-time-delta er `sessionMax − historicalBest`; de er identiske hver
  gang all-time-bedste blev sat inde i den igangværende blok, hvilket er normaltilfældet for en
  løfter der gør fremskridt.
- **Tilvalgt løsning:** Ejerens form **(A)**. `allTimeForHero` er hejst op over kortets
  caption-linje, og `blockBestIsAllTimeBest` sammenligner de to deltaer **som de strenge
  `formatSignedKg` giver** — 0,1 kg er den præcision læseren får, så det er den præcision
  sammenligningen skal ske i. Er de lig hinanden, erstattes label + række + chip af én linje:
  `"Block best is also the all-time best."` Divideren bliver, så kortet ikke skifter form.
  Er de forskellige, står blokken uændret.

  Linjen "Block best, not all-time." udelades **kun** i den kollapsede tilstand. Se
  `owner_decisions.md`: AC-11b og AC-11c modsiger hinanden, og AC-11b er den med en bindende
  golden bag sig.
- **Fravalgte alternativer:** form (B), at udelade blokken helt — ejerens valg, ikke mit.
  At sammenligne `Double`-værdierne direkte frem for de formaterede strenge: to deltaer der er
  0,04 kg fra hinanden trykker samme streng og ville stadig se ud som en gentagelse.
- **Acceptkriterier adresseret:** AC-11, AC-11b, delvist AC-11c (se owner-posten).
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** ny golden `post-session-report-block-is-alltime` + testen
  `post session report when block best is all time best`, som tæller strengen med
  `assertCountEquals(1)` på det **umergede** træ frem for at nøjes med billedet. Dertil
  `post session report keeps both deltas when they differ`, der holder AC-11b oppe uden at
  optage en anden golden.
- **Evidens:** billedet er åbnet og læst: `+27.1 KG` står én gang, linjen står under divideren,
  "Block best, not all-time." er væk, `+1.7 KG` for JM Press Smith er urørt.
- **Resterende risiko:** kortets højde afhænger nu af en talsammenligning. To sessioner i træk kan
  give kort af forskellig højde uden synlig grund — den skyggerisiko handoffen skrev om form (B)
  gælder også (A), bare med én linje i stedet for nul.
- **Opfølgning:** ejer-review af ordlyden og af AC-11c-afvejningen.

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-12)

- **Status:** `IMPLEMENTED`
- **Severity:** HIGH
- **Problem:** Fra rapporten var der to tryk og en bekræftelse til "Delete Workout" — en
  uigenkaldelig handling på en skærm der ikke kan vise ét eneste af de sæt den ville slette.
  `finishWorkout` sætter `isCompleted = true` og `isSessionFinished = true` i samme funktion, og
  menuen gatede på det første. `setEditCompletedSession(true)` rydder ikke det andet.
- **Tilvalgt løsning:** Ejerens form **(A)**. `ScaffoldUiState` bærer nu `isSessionFinished` og to
  udledte properties, `canEditSets` og `canDeleteWorkout`, som begge kræver `!isSessionFinished`.
  Menuens to `if` kalder dem.
- **Fravalgte alternativer:** form (B), at "Edit Sets" lukker rapporten — ejerens valg, ikke mit.
  At inline `&& !isSessionFinished` i menuen: samme adfærd, men acceptkriteriet er en JVM-test på
  ViewModel'en, og den kan ikke se en Compose-menu.
- **Acceptkriterier adresseret:** AC-12.
- **Filer ændret:**
  `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`,
  `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`
- **Verifikation:** `WorkoutSessionViewModelTest`,
  `finishing a session does not leave the edit path open`. Den driver et rigtigt `finishWorkout`
  gennem `FakeWorkoutPageLoader` og asserterer: rapporten er oppe, siden er completed, og
  **ingen af de to punkter tilbydes**; at `setEditCompletedSession(true)` under rapporten ikke
  lægger den røde handling tilbage; og at `dismissSessionSummary()` giver begge tilbage, så
  rettelsen ikke har lukket vejen til at slette en session logget på forkert dato.

  **Verificeret RØD først** — ikke krævet af AC'et, men PSM-12 er rundens HIGH: med de to
  properties sat tilbage til de gamle gates fejler den med
  `java.lang.AssertionError: Edit Sets must not be offered over the report`.

  **Rækkevidde efterprøvet, ikke antaget:** `grep -n "canEditSets\|canDeleteWorkout" IronLogScaffold.kt`
  giver linje 335 og 377, altså de to `if` der bygger menupunkterne. Ingen anden gate læser
  `isCurrentPageCompleted` eller `isEditingCompletedSession` alene til dette formål.
  Regel 27 overholdt: intet `runTest`, intet `advanceUntilIdle`, kun `scheduler.runCurrent()`.
- **Resterende risiko:** en session logget på forkert dato kan ikke slettes **mens dens rapport
  står**. Den kan slettes bagefter, hvilket testens tredje del beviser — men det er ét trin mere
  end før, og det er prisen ved form (A).

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-13)

- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** Neutral-chippens fyld er `surfaceVariant`, altså bit-identisk med KPI-flisen den
  ligger på (1,00:1). Kanten var `outlineVariant`: 2,39:1 lys og 2,09:1 mørk mod 3:1-gulvet.
- **Tilvalgt løsning:** `signalPalette(SignalRole.NEUTRAL).border` = `ControlBorder`
  (6,87:1 / 5,96:1). Rettet i `Theme.kt`, som er den eneste definition — se `owner_decisions.md`
  for søgningen der viser at `KgDeltaChip` er den eneste forbruger.
- **Fravalgte alternativer:** at hæve `outlineVariant` globalt. `solve-alpha` siger alpha 0,80 lys
  og 1,00 mørk for 3:1, hvilket rammer hver eneste række-divider i appen. Ikke det specen beder om.
- **Acceptkriterier adresseret:** AC-13, AC-13b.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt`,
  `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **AC-13b, de to modstridende kommentarer:** `:2530` var den forkerte — *"Neutral = surface-fill
  på surfaceVariant-kortet (kontrast)"* påstod at fyldet er `surface` på et `surfaceVariant`-kort
  og dermed bærer kontrasten selv. Koden siger `tint = surfaceVariant`, så fyldet er 1,00:1 og
  kontrasten fandtes ikke. Rettet. `:2372`s beskrivelse var den rigtige — fyldet ER surfaceVariant
  og hairlinen findes for at holde chippen separabel — og står, med tokennavnet opdateret fra
  `outlineVariant` til `ControlBorder`, som ellers ville gøre den rigtige kommentar forkert.
- **Verifikation:** `verifyDesign` grøn efter genoptagelse af `tokens-light`/`tokens-dark`.
  **Ændringen er målt, ikke påstået:** 2360 px (lys) / 2350 px (mørk) afviger, alle inden for
  x 116-445, y 1163-1228 — 330 × 66 px = NEUTRAL-swatchen i `SignalRoles()`, 120 × 24dp. Ingen
  anden rolle og intet andet på token-arket flyttede sig.
- **Resterende risiko:** chippen bærer nu en kraftigere kant end kortet omkring den
  (`CardHairline`, 2,14:1 / 2,54:1, et stående valg). Handoffen forudsiger det, og PSM-04's post
  accepterer prisen ét sted i forvejen; det er tredje gang samme afvejning tages.

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-14)

- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** `PostWorkoutSurveyDialog` havde **nul** goldens. Tre af runde 1's ID'er — PSM-02,
  PSM-03, PSM-05 — stod åbne af den grund alene, med den begrundelse at en Compose-test ville
  kræve `connectedAndroidTest`.
- **Tilvalgt løsning:** to nye testfiler.
  - `SegmentedGridRowTest` (JVM, Robolectric): `re-tapping the selected cell reports null` og
    `each cell carries the radio role and its selected state`. Kontrollen renderes direkte, ikke
    gennem arket — adfærden er `SegmentedGridRow`s egen, og arket ville lægge et dialogvindue
    mellem assertionen og den.
  - `PostWorkoutSurveyScreenshotTest`: seks goldens, tre tilstande × to temaer.
- **Runde 1's begrundelse var efterprøvet forkert.** `performClick` og semantik-træet kører på JVM
  under Robolectric i dette repo (`BlockLiftsLargeFontScreenshotTest.kt:110`, `OverallCardTest`),
  og det er bevist her ved at begge tests kører.
- **AC-14b: kørt RØD først.** Med `onValueChange(if (selectedValue == option) null else option)`
  sat tilbage til `onValueChange(option)` i **begge** bånd fejler testen med, ordret:

  ```
  java.lang.AssertionError: the second tap on the same cell must hand back null,
  not the value again expected:<[3, null]> but was:<[3, 3]>
  ```

  Kontroltesten `each cell carries the radio role and its selected state` forblev grøn i samme
  kørsel (`2 tests completed, 1 failed`), hvilket lokaliserer fejlen på genklikket og ikke på
  fixturet. Produktionskoden er derefter gendannet fra en kopi og efterprøvet med `grep -c`: 2
  forekomster, som før.
- **Teknisk: `captureScreenRoboImage`, ikke `onRoot().captureRoboImage`.** `ModalBottomSheet`
  renderer i sit eget vindue, så kompositionen under testreglens rod er den tomme vært bag
  scrimmen. `captureScreenRoboImage` tager alle Robolectric-vinduer i dybdeorden. Ingen ny
  dependency: `espresso-core`, som den bruger, kommer transitivt med `roborazzi` (verificeret i
  dens POM).
- **Et fund undervejs, som er PSM-14's egen lektie igen:** første optagelse af
  `post-session-survey-selected-*` **så rigtig ud og var forkert** — sleep 5 var markeret, RPE 10
  var ikke, fordi `onAllNodesWithText("10")[0]` ramte en anden knude end `onNodeWithText("10")`.
  Den ville være blevet committet som bevis for PSM-01's sammenligning af normal og kritisk
  markering. Fixturet asserterer nu sig selv (`assertIsSelected()` efter hvert klik) frem for at
  stole på billedet. **En fixtur sat med klik skal asserteres, ellers optager goldenen bare en
  anden tilstand end den hedder** — præcis fejlen der gjorde runde 1's `…-ark-moerk-tomt-…`
  ubrugelig.
- **Acceptkriterier adresseret:** AC-14a, AC-14b, AC-14c, AC-14d (rendering; kontrasten måles af QA).
- **Filer ændret:**
  `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/SegmentedGridRowTest.kt` (ny),
  `app/src/test/java/com/example/mymenuapp/screenshots/PostWorkoutSurveyScreenshotTest.kt` (ny),
  og seks nye goldens i `app/src/test/screenshots/`.
- **Evidens:** alle seks billeder er åbnet og læst. PSM-05's advarsel — gult ikon +
  "3 sets still incomplete" på amber tint — er **set rendret for første gang i nogen runde**.
- **Resterende risiko:** `[UMÅLT]` — om TalkBack faktisk **læser** valgtilstanden op. Semantikken
  er asserteret; oplæsningen kan ikke afgøres, og TalkBack må ikke tændes (CLAUDE.md regel 30).
  **PSM-03 forbliver delvist åben og må ikke markeres PASS.**

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-15)

- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** "Wk 3" står to gange på skærmen — i top-barens undertitel og i periodiseringschippen.
- **Tilvalgt løsning:** chippen dropper `Wk N ·`-præfikset og læser
  `"session $effectiveDone of $weekSessionsTotal"`. `effectiveDone` er urørt — den findes fordi
  tælleren er et snapshot af FULDFØRTE sessioner og ellers printer "session 0 of 5" lige efter at
  man har afsluttet en.
- **Fravalgte alternativer:** at fjerne ugen fra top-baren i stedet. Den er permanent på skærmen og
  er den eneste der har den; chippen er den der gentager.
- **Acceptkriterier adresseret:** AC-15.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** asserteret i `post session report keeps both deltas when they differ`
  (`"session 1 of 5"` findes, `"Wk 3 · session 1 of 5"` findes ikke) og synlig på goldens
  `post-session-report-block-is-alltime`, `-no-sets` og `-first-session`.
- **Afvigelse fra `review-evidence.md`, skrevet frem frem for tiet ihjel:** AC-15 siger at det skal
  pinnes på `post-session-report-light`. **Chippen ligger under folden i netop den golden** — også
  før denne runde, fordi skærmen scroller og optagelsen er ét viewport. Pixelbeviset ligger derfor
  på de tre andre; på `-light` er kriteriet lukket med en assertion på samme fixtur.
- **Resterende risiko:** ingen kendt.

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-16)

- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** Periodiseringskortets quiet-gren er bundtung: en `Spacer(8.dp)` efter chippen med
  intet under sig, oven i kortets egen bundpadding.
- **Tilvalgt løsning:** den afsluttende `Spacer` i `else`-grenen er væk. Advance-grenens `Spacer`
  ligger MELLEM knappen og statuschippen og er urørt.
- **Acceptkriterier adresseret:** AC-16.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation — MÅLT, med metoden skrevet ud.** `ui-measure` kunne ikke køres (kandidatfund 3),
  så målingen er taget med et 20-liniers Java-program mod `javax.imageio`: det rapporterer pr.
  billedrække den dominerende farve og antallet af distinkte farver, hvilket lokaliserer kanter og
  glyffer på samme måde som `rhythm`.

  Målt på **`post-session-report-no-sets`** frem for `post-session-report-light`, af samme grund
  som PSM-15: kortet er kun helt inde i viewportet på den førstnævnte. 2,75 px/dp.

  | Mål | Px | dp |
  | --- | --- | --- |
  | Kortets øverste kant (`CardHairline`) | y 952-954 | 3px = 1dp streg, som forventet |
  | Kortets indre top → "Periodization"-glyffernes top | 955 → 999 = 44px | 16,0dp (inkl. tekstens ascent-leading) |
  | Chippens fladeunderkant → kortets indre bund | 1157 → 1187 = 30px | **10,9dp** |
  | Kortets nederste kant | y 1188-1190 | |

  Boks-mod-boks, altså sammenlignelige mål: kortets **top-padding 12,0dp** (33px, uafhængigt
  bekræftet i samme billede — `Spacer(12.dp)` mellem labelens glyfbund y 1016 og chippens top
  y 1053 måler 37px = 33px + ~4px descent-leading) mod **bund 10,9dp**. **Forskel 1,1dp**, inden
  for AC-16's 2dp. Før: 30 + 22 = 52px = **18,9dp**, altså 6,9dp skæv. De 22px er præcis de 8dp
  der udgik.
- **Resterende risiko:** målingen er taget med mit eget værktøj frem for skillens. **QA bør gentage
  den med `ui-measure rhythm`**, som `review-evidence.md` allerede kræver.

## [2026-08-19] - Implementering: `postsessionsheet-metrics` (#PSM-17)

- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** Med `totalCompletedSets == 0` renderer hverken sammenligningskortet eller UX-11's
  linje — begge er gated på `> 0`. Skærmen viste 0 KG, 0 PR'er og `—` uden ét ord om at sessionen
  ikke registrerede noget. Nåelig: `finishWorkout` har ingen sætoptællings-vagt.
- **Tilvalgt løsning:** en `else`-gren med én linje i samme form som UX-11's (Info-ikon 24dp,
  8dp luft, `bodySmall` i `onSurfaceVariant`): `"No sets completed — nothing was recorded."`
- **Fravalgte alternativer:** at genbruge UX-11's linje. **UX-11's egen kommentar forbyder det**
  eksplicit, og den begrundelse er rigtig: uden fuldførte sæt bliver der heller ikke registreret
  noget, så et løfte om et grundlag næste gang ville være falsk. Linjen konstaterer derfor og
  lover ikke. Ordlyden er `[AUTO-BESLUTTET]`, se `owner_decisions.md`.
- **Acceptkriterier adresseret:** AC-17.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** ny golden `post-session-report-no-sets` + testen
  `post session report with no completed sets`, som også asserterer at UX-11's linje **ikke**
  optræder. Kæden if / else-if / else er nu udtømmende: der findes ingen kodesti hvor
  sammenligningszonen er helt tavs.
- **Resterende risiko:** billedet er læst, og tilstanden er stadig meget tom — ~500dp mellem
  periodiseringskortet og footeren. Det er ikke dette ID's spec; se kandidatfund 1.

## [2026-08-19] - Fravalgt: `postsessionsheet-metrics` (#PSM-Q1)

- **Status:** `SKIPPED`
- **Problem (revieweren):** Duration-flisens delta er med vilje NEUTRAL, fordi "a longer session
  is neither good nor bad" — appen siger altså selv at tallet hverken er godt eller skidt, hvilket
  er svært at knytte til en beslutning.
- **Ejerens svar 2026-08-19:** Duration-flisen bliver som den er. Tallet er kontekst, ikke en dom.
  Rør den ikke, og genrejs den ikke.
- **Handling:** ingen. Flisen, dens `deltaPositive = false` og kommentaren over den er urørte.
  Skrevet her, så en senere runde ikke rejser den igen som et fund.

## [2026-08-19] - Fravalgt: `postsessionsheet-metrics` (#PSM-N5, #PSM-N6, #PSM-N7)

- **Status:** `SKIPPED`
- **Begrundelse:** ingen af de tre er et ID i action-tabellen, og opgaven navngav præcis hvilke
  der skulle bygges. `docs/agent-preamble.md` afsnit 7: runden bliver ikke bredere.
  - **PSM-N6** (`KpiBlock`s `emphasis`-parameter uden call sites) siger *"slet parameteren når
    filen røres"*, og filen ER rørt. Fravalgt alligevel: den er ikke et acceptkriterium, og enhver
    ændring i `KpiBlock` er en ny optagelse af fire goldens for noget ingen har bedt om.
    **Søgningen er stadig gyldig:** `grep -rn "emphasis =" app/src/ --include=*.kt` giver to hits,
    begge `RowEmphasis` i program-builderen, altså et andet symbol. Parameteren er død.
  - **PSM-N5** (`RpeStatusKpiBlock` som håndbygget tvilling til `KpiBlock`) er en refaktorering.
  - **PSM-N7** (to tavse `return@launch` i `exportSessionData`) er ikke nåelig fra rapporten.

## [2026-08-19] - Hovedbogen: `postsessionsheet-metrics` (#PSM-L1, #PSM-L2)

- **Status:** `IMPLEMENTED`
- **PSM-L1:** `owner_decisions.md`s "Åbent efter PSM-07" er lukket som
  `[LUKKET 2026-08-19 — UX-10, ejerens valg; målt 0,0dp]`, i samme ændring som rundens kode og
  ikke i en oprydning bagefter. Alle tre af postens påstande var forkerte fra 2026-08-17.
  Begrundelsen står; kun dommen er vendt.
- **PSM-L2:** posten om `UX-01`…`UX-11` står nedenfor, skrevet ud fra de tre commits frem for
  genopfundet.

## [2026-08-17] - Implementering: `postsessionsheet-metrics` (#UX-01 … #UX-11)

**Skrevet i efterhånd 2026-08-19 (PSM-L2). Ikke min runde.**

En hel runde ændrede `PostSessionFlashScreen` 2026-08-17 og efterlod **intet spor** i denne mappe
— hverken her, i `owner_decisions.md` eller i handoffen. Den findes kun i tre commit-beskeder og i
kodekommentarer. Det er `docs/agent-preamble.md` afsnit 9b's fejlform i den anden retning: her er
det **rettelsen** der ikke nåede opgørelsen, og prisen var at handoff v1's tabel og
`owner_decisions.md` stod med forældede domme i to døgn.

- **Commits:** `6088278`, `1e004ba`, `44d720e`
- **Kilde:** commit-beskeder og de `UX-NN`-mærkede kommentarer i `WorkoutSessionComponents.kt`.
  **Begrundelserne herunder er citeret derfra, ikke rekonstrueret.** Hvor en kommentar ikke siger
  hvorfor, står der ikke noget.
- **Hvad runden gjorde**, som det kan læses i koden i dag:
  - `UX-01` — bundbjælkens 1:1-vægtning mellem `DONE` og `EXPORT CSV` ophævet; Export demoteret,
    ikke skjult. `DONE` tilbage til `PrimaryActionHeight` (56dp).
  - `UX-02` — øvelsesnavne i "flere block-PR'er"-rækkerne er `bodyMedium` (Inter), ikke
    `labelMedium` (JetBrains Mono), så et øvelsesnavn ikke står i en anden skrift end hero-navnet.
  - `UX-03` — Export CSV's label er `onSurfaceVariant`, ikke `primary`: én blå pr. emphasis-tier.
  - `UX-04` — "Lower volume expected"-noten flyttet ud af Volume-flisen til fuld bredde under
    rækken, fordi den satte højden på BEGGE fliser gennem `IntrinsicSize.Max`.
  - `UX-05` — `hasRpeData == false` renderede tre bindestreger; statusrækken går, overskriften og
    captionen forklarer i ord.
  - `UX-06` — "SESSION REPORT"-eyebrow'en fjernet; Block PRs-flisens nul-caption gjort parallel
    med dens ikke-nul.
  - `UX-07` — "RPE / vs plan"-kolonnen ved siden af tallet reduceret til "RPE".
  - `UX-08` — de øvrige block-PR'er navngives og tælles, så KPI-flisens tal har sine medlemmer.
  - `UX-09` — "Block best is the fair comparison here." → "Block best, not all-time."
  - `UX-10` — **ejerens valg**, citeret i koden: *"ejeren har nu bedt om at de fire læser ens"*.
    Statusrækken i `RpeStatusKpiBlock` flyttet fra OVER værdien til under. Det lukkede PSM-07's
    åbne halvdel; se PSM-L1.
  - `UX-11` — "Nothing to compare against yet"-linjen, gated på `totalCompletedSets > 0`.
  - Dertil `PostSessionFlashScreenshotTest` med fire goldens, og tab-baren fjernet fra skærmen.
- **Status:** `IMPLEMENTED` — skibet og i drift siden 2026-08-17.
- **Resterende risiko:** `owner_decisions.md` har **ingen post for `UX-10`**, som er et ejervalg.
  Ordlyden ovenfor er alt der findes. Kommer spørgsmålet op igen, er koden kilden, ikke en post.

## Kandidatfund — ikke bygget

Fundet under runden. **Ikke bygget** (`docs/agent-preamble.md` afsnit 7); skrevet ned så de ikke
skal findes forfra.

1. **`post-session-report-no-sets` har ~500dp tomt under periodiseringskortet.** Samme tomhed som
   `UX-11` blev skrevet for i nabotilstanden. PSM-17 giver nu en linje, men den ligger i
   sammenligningszonen og hullet er nedenunder. Set på goldenen.
2. **Volume-flisens delta bygger sin egen fortegnsstreng inline**
   (`val sign = if (d >= 0.0) "+" else "−"`) frem for at gå gennem `formatSignedKg`, som findes
   til netop det, og hvis dokumentation beskriver præcis den slags håndskrevne kopi som problemet.
   Den er korrekt i dag — `Locale.US` og ægte minus — men den er en kopi af en regel der har ét
   sted.
3. **`ui-measure` kan ikke køres i dette træ.** Skillen er en Python-fil, og der er hverken
   `python`, `python3`, `py`, node eller ImageMagick på maskinen (`command -v` og `where.exe` på
   alle seks giver intet). Enhver runde der får en måleopgave her, rammer det samme. En
   `java`-baseret pixelaflæsning virker og er hvad PSM-16 er målt med.

## [2026-08-23] - PSM-03 lukket af ejeren

PSM-03 (selection-semantik) er lukket på ejerens beslutning. Semantik-halvdelen var allerede
asserteret (`SegmentedGridRowTest:90`, AC-14c PASS); den hørbare halvdel forbliver `[UMÅLT]`
— ingen har hørt oplæsningen, og ejeren frafaldt kravet. Statuslinjerne er flippet i
`qa-report.md` og handoffens §17 samme aften. De øvrige åbne noter (PSM-Q1, PSM-N4…N7) er
urørt.

## [2026-08-24] - Implementering: `postsessionsheet-metrics` (#PSM-18)

- **Status:** `IMPLEMENTED`
- **Severity:** HIGH
- **Handoff-fil:** `docs/postsessionsheet-metrics/handoffs/postsessionsheet-metrics-handoff.md`,
  version 4, §10-11.
- **Problem:** når `totalCompletedSets == 0` eller intet er at sammenligne med, renderer
  hero-sammenligningskortet slet ikke, og den scrollende `Column` (ingen
  `Arrangement.SpaceBetween`/`weight`) fordeler ikke restrummet — footeren er et separat,
  bund-forankret `Scaffold`-slot uafhængigt af indholdets højde. Målt før rettelsen (denne runde,
  genmålt mod HEAD `e0c7060`): **292,0dp** (`post-session-report-no-sets`) og **285,5dp**
  (`post-session-report-first-session`), mod **32,4dp** i normaltilstanden — samme tal handoffen
  citerer. Lukker samtidig **kandidatfund 1 fra 2026-08-19** ovenfor (der dengang eyeballede
  "~500dp") og observationen i `owner_decisions.md` (`UX-11`s lukning): begge lod det stå ubygget.
- **Tilvalgt løsning — ejerens form (A), interview 2026-08-24, ikke til forhandling:** en
  `heroCardPresent`-boolean (samme betingelse som hero-kortets eget `if`, hoistet til før
  `Scaffold`s content-`Column` oprettes, så arrangementet kan bruge den) styrer et betinget
  `verticalArrangement` på den scrollende `Column`: `Arrangement.Top` uændret når kortet er til
  stede (AC-18b), ellers en selvskrevet `centeredWithGapCap(maxGap)` — en
  `object : Arrangement.Vertical` (ikke en `fun interface`-lambda; Compose 1.12's
  `Arrangement.Vertical` har en `spacing`-property ved siden af `arrange`). Den regner
  `leftover = totalSize − Σsizes`, sætter `bottomGap = min(leftover, maxGap)` og skubber ALT
  restrum ud over loftet op foran første barn i stedet. **Samme mekanisme i begge gated grene**,
  ejeren bekræftede eksplicit at de ikke skal behandles forskelligt.

  **Loftet alene rakte ikke til AC-18's ≤60dp, målt — ikke antaget.** Med `maxGap = 48.dp` var det
  reelle, `ui-measure rhythm`-målte gab stadig **128,4dp**. Årsagen, fundet ved at måle et
  kalibreringsbuild med `maxGap = 0.dp` (gav præcis **80,4dp**, lineært og reproducerbart): der er
  et **fast gulv uafhængigt af arrangementet**, som `AC-18` alligevel tæller med, fordi
  `review-evidence.md` binder målingen til den fulde `rhythm --box 0:1080:0:2400`-kommando —
  gulvet er footerens **egen** interne afstand fra `BackupAgeLine`s første linje til dens egen
  `Surface`-topkant (målt **32,4dp**, identisk med normaltilstandens HELE gab — dvs. i
  normaltilstanden er Column-siden af gabet reelt ~0), plus `Column`ens egen `24dp`
  bundpadding, plus den daværende ubetingede trailing `Spacer(24.dp)`. `24+24+32,4 = 80,4dp`,
  eksakt match til målingen.

  To yderligere, minimale justeringer — kun i de gated grene, samme mekanisme-familie, ikke en ny
  UX-beslutning:
  1. Den ubetingede trailing `Spacer(24.dp)` (sidste barn i `Column`en) er nu betinget på
     `heroCardPresent` — den var redundant med det nye loft, som nu selv ejer det rum.
  2. `Column`ens egen bundpadding (tidligere `.padding(horizontal = SheetPadding, vertical =
     24.dp)`, én kombineret kaldelse) er splittet, så `bottom` er `24.dp` uændret når kortet er
     til stede, ellers `8.dp` (samme lille afstandsenhed som allerede bruges gennemgående i denne
     fil).

  Endeligt valgt `PostSessionGapCap = 8.dp`. Regnestykke, EFTERPRØVET med `ui-measure rhythm`, ikke
  udledt: `8 (cap) + 8 (reduceret bundpadding) + 32,4 (footerens faste afstand) = 48,4dp`.
- **Fravalgte alternativer:**
  - **Form (B)** — vægtet `Spacer` med et loft — tilbudt og fravalgt af ejeren ved interviewet.
    Ville desuden ikke virke uændret: `verticalScroll` måler denne `Column`s børn med
    `maxHeight = Constraints.Infinity`, og `Modifier.weight()` kræver en begrænset akse.
  - Ren `Arrangement.Center` uden loft — afvist i handoffens egen skyggerisiko-note. Efterprøvet:
    på netop dette viewport ville det stadig lade ~146dp stå tilbage (halvdelen af 292dp), langt
    over AC-18's 60dp.
  - At røre footerens egen `BackupAgeLine`/padding for at lukke det sidste hul — uden for scope:
    footeren er fælles for ALLE tilstande på skærmen, og PSM-18 handler om content-Column'en, ikke
    footeren. De 32,4dp derfra er accepteret som en given konstant, ikke noget der skal ændres.
- **Acceptkriterier adresseret:** AC-18, AC-18b.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Målt EFTER rettelsen, samme kommando som handoffen brugte**
  (`ui-measure rhythm --box 0:1080:0:2400 --px-per-dp 2.75`), på friskt genindspillede goldens
  (`./gradlew recordRoborazziDebug --tests "…PostSessionFlashScreenshotTest"` mod denne kode):

  | Golden | Før | Efter | Krav |
  | --- | --- | --- | --- |
  | `post-session-report-no-sets` | 292,0dp | **48,4dp** | ≤60dp (AC-18) |
  | `post-session-report-first-session` | 285,5dp | **48,4dp** | ≤60dp (AC-18) |
  | `post-session-report-light` (normaltilstand) | 32,4dp | **32,4dp** (uændret, 0dp afvigelse) | ±2dp (AC-18b) |

  **Kun disse to goldens ændrede sig** — verificeret med `git diff --stat` på
  `app/src/test/screenshots/`: `post-session-report-first-session.png` og `-no-sets.png`.
  `-light`, `-dark`, `-backed-up`, `-block-is-alltime` og alle seks `post-session-survey-*`-goldens
  er byte-identiske (md5 uændret) — AC-R1/AC-R2/AC-R3 er ikke rørt.

  Alle tre porte grønne på fuld kørsel: `testDebugUnitTest` (1014 tests, 0 fejl),
  `assembleDebug`, `verifyDesign` (`designRules` + `verifyRoborazziDebug`, inkl. de to
  genindspillede goldens). `printTestCount` viser stadig **1014** — ingen nye tests, kun ændrede
  renderinger, `docs/baseline.md` er derfor urørt.
- **Resterende risiko:**
  - **Mørkt tema for de to gated grene er `[UMÅLT]`** — ingen goldens findes for `no-sets`/
    `first-session` i mørk, hverken før eller efter denne runde (`review-evidence.md`s Runde 3-liste
    krævede kun de tre lyse goldens ovenfor). Mekanismen er selv tema-uafhængig (ingen
    farvebetinget logik, kun `dp`-baseret arrangement/padding), men det er en påstand om koden,
    ikke en måling — QA eller en senere runde bør optage `-no-sets-dark`/`-first-session-dark`
    hvis mørkt tema skal lukkes målt.
  - `48,4dp` har ~11,6dp margin til AC-18's 60dp-loft, hvilket er bevidst — 80,4dp-gulvet er
    målt præcist, men et fremtidigt skift i footerens egen indre afstand (fx en ny linje i
    `BackupAgeLine`) ville ændre det uden at dette ID's kode rører ved det.

## [2026-08-24] - Implementering: `postsessionsheet-metrics` (#PSM-19)

- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Handoff-fil:** `docs/postsessionsheet-metrics/handoffs/postsessionsheet-metrics-handoff.md`,
  version 4, §10-11.
- **Problem:** `WorkoutSessionComponents.kt` (nu `:2055`, var `:1999`) — sammenligningskortets
  header læste `"e1RM vs $blockName Best"` (ingen punktum) i blok-grenen og
  `"e1RM vs. All-Time Best"` (punktum efter "vs") i All-Time-grenen. Samme label, to
  tegnsætninger.
- **Tilvalgt løsning — ejerens valg, bekræftet ved interview 2026-08-24, ikke til forhandling:**
  punktummet fjernet: `"e1RM vs All-Time Best"`. Blok-grenen (allerede fotograferet og godkendt
  gennem tre runder) er urørt og vinder tegnsætningen.
- **Fravalgte alternativer:** at beholde punktummet og tilføje det til blok-grenen i stedet — dette
  var det alternativ handoffen selv nævner blev tilbudt ejeren og afvist.
- **Acceptkriterier adresseret:** AC-19.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** kodelæsning — begge grene er nu byte-identiske efter "e1RM vs" bortset fra
  selve navnet, bekræftet med `grep -n "e1RM vs" WorkoutSessionComponents.kt`.
  `grep -rn "e1RM vs\. All-Time Best"` over `app/src/` giver nul hits efter rettelsen; ingen test
  asserterede på den gamle streng (samme søgning før rettelsen gav kun kildelinjen selv). Ingen ny
  golden for testing-fase (PEAK/DELOAD) — `review-evidence.md` markerer den som valgfri, og den
  gren har fortsat nul goldens (urørt state-gap, ikke denne runde).
- **Resterende risiko:** ingen kendt. Testing-fase-grenen (`isNonTestingPhase == false`) forbliver
  ufotograferet — samme åbne state-gap handoffen selv noterer, ikke skabt af denne rettelse.
## [2026-08-24] - Runde 3 afsluttet: ejerbeslutning + dækning + evidens (QA-forskelle 1-6)

- **PSM-18 — ejerbeslutning (QA runde 3, forskel 1-2):** form (A) accepteret; **loftet er det bærende krav** (AC-18 ≤60dp vinder, jf. §11's egen skyggerisiko-note), "centreres" betyder herefter *"centreres op til loftet; overskydende rum lægges over indholdet"*. §11 og AC-18 i handoffen præciseret med beslutningen. PSM-18 lukket på den læsning.
- **Resterende risiko, nu ført (QA forskel 3):** rettelsen fjerner hullet under kortene (292,0 → 48,4dp / 285,5 → 48,4dp), men rummet er bevaret til pixlen ovenover: **+243,6dp** (`no-sets`, 28,4 → 272,0dp) / **+237,1dp** (`first-session`, 28,4 → 265,5dp) — "WORKOUT COMPLETE" begynder under viewportens lodrette midte. Det er den dokumenterede konsekvens af ejerens form (A)-valg med loft; genåbn PSM-18 hvis det senere vurderes som en fejl.
- **PSM-19 dækning (QA forskel 4):** `PostSessionFlashScreenshotTest` +1 test — `topBlockLiftName = null` tvinger `else`-grenen ("e1RM vs All-Time Best"), og blok-grenen ("e1RM vs Intensification Best") pindes i samme test. Grenen eksekverede før i nul af syv tests (den eneste `periodization`-fixtur er INTENSIFICATION).
- **Evidens (QA forskel 6):** `postsession-report-{nosets,firstsession}-runde3.png` var før-evidens under et efter-navn (md5-identiske med HEAD-goldens) — omdøbt til `-foer-runde3.png`, og de rigtige efter-kopier (`-efter-runde3.png`, fra arbejdstræets genoptagne goldens) lagt ved siden af. `-light` omdøbt til `-efter-runde3.png` (byte-identisk før/efter, md5 bevist i QA).
- **Mørkt tema forbliver `[UMÅLT]`** (QA §4, ikke-blokerende): tema-invarians målt transitivt; to `capture(..., dark = true)` ville lukke det direkte — kandidatfund, ikke bygget.