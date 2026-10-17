# Implementeringslog — exercise-library

## 2026-08-14 - Implementering: `exercise-library` (#PR-12)

- **Handoff-fil:** `docs/exercise-library/handoffs/exercise-library-handoff-pr12.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** `ExerciseDao` joiner sidste gennemførte sæt ind i `ExerciseWithMeta`, og feltet
  rejser hele vejen til rækken uden at blive læst. Swap-beslutningen træffes på navn og udstyr
  alene, mens tallene ligger i samme query.
- **Tilvalgt løsning:**
  - `latest.maxCreatedAt as lastPerformedAt` selecteres nu ud af den eksisterende subquery.
    Feltet er `Long?` med default `= null`, fordi `SetInput.createdAt` er `Long` (epoch millis) —
    **ingen ny `TypeConverter`.** `Converters.kt` har en `Instant ↔ Long`-konverter, men kolonnen
    er ikke en `Instant` i skemaet, og en ny konverter til samme type ville være regel 14's fejlform.
  - Recency-bucketingen udtrukket til `formatRecencyBucket(days: Long)` i den eksisterende
    `ui/components/Formatters.kt` (ingen ny fil). Tærsklerne 7 og 30 findes nu ét sted.
  - `lastPerformanceLabel(meta, today)` — `internal`, ren, tager `today` som parameter, så
    tærsklerne kan testes uden kalenderen. Bruger den eksisterende `formatWeight` og logskærmens
    `vægt×reps`-form uden mellemrum om `×`.
  - Rækken fik `lastPerformanceLabel: String? = null` og renderer den som `RowMeta` under
    `metaLabel` — samme rolle som logskærmens `"Last: …"` (`WorkoutSessionComponents.kt:496`).
  - En kommentar over queryen forklarer SQLites bare-kolonner-med-`MAX()`-udvidelse, så den næste
    læser hverken "retter" den eller mistror tallet.
- **Fravalgte alternativer:**
  - *`isSwapMode` som parameter på rækken.* En nullable streng gør det samme; rækken skal kende
    den tekst den viser, ikke den tilstand skærmen er i.
  - *Kopiere `formatRecency` ind i biblioteket.* Det ville give to steder at ændre 7/30.
  - *En placeholder når der ingen historik er* ("Never performed"). Afvist af samme grund som
    P-07 fjernede "Not started yet" fra programlisten: teksten bar kun fraværet af data og blev
    gentaget ned gennem listen.
  - *`"Last session: …"`.* Usandt — se resterende risiko.
- **AC3, `"Trained today"`:** den delte funktion returnerer `"today"` for `days <= 0`, og
  **programlisten særbehandler den gren** (`if (days <= 0L) "Trained today" else "Last trained …"`).
  Valgt fordi biblioteket ellers selv skulle have håndteret nul dage, og det ville være en anden
  definition af den samme sag. Programlistens fem tekster er ordret uændrede; `days == 1L`-grenen
  er slået sammen med `days < 7L`, som producerede nøjagtig samme streng ("1d ago") — pinnet i
  `RecencyBucketTest`.
- **AC4, højden:** efterprøvet. `IronLogRow` bruger `.heightIn(min = minHeight)`
  (`IronLogRows.kt:261`), ikke en fast `height`. Den ekstra linje vokser altså rækken frem for at
  blive klippet. `SetRowHeight` er et gulv, ikke et loft.
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC8, AC9.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/data/local/ExerciseDao.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/components/Formatters.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/components/RecencyBucketTest.kt` (ny)
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/exercises/library/LastPerformanceLabelTest.kt` (ny)
- **Verifikation:** `./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, kørt hver for sig,
  begge grønne. 50 XML-filer i `app/build/test-results/testDebugUnitTest/`, `tests=737`,
  `failures=0 errors=0 skipped=0`. Baseline 725 → 737 (+12). `ExerciseLibraryViewModelTest` (15)
  og `TrainingProgramListViewModelTest` (5) uændrede og grønne. KSP kørt med `--rerun-tasks`: ingen
  Room-warnings, hverken om ikke-mappede felter eller ubrugte kolonner.
- **Evidens:** ingen nye screenshots — enheden er ikke rørt (CLAUDE.md regel 3b). Linjen er
  verificeret på adfærd i unit-tests, ikke visuelt. `docs/exercise-library/review-evidence.md`
  ejes af revieweren og er ikke ændret.
- **Resterende risiko:**
  1. **Linjen er ét sæt, ikke en session.** Queryen giver det seneste gennemførte `set_input`.
     Logskærmen kan skrive `"Last: 3 × 100×5"`; biblioteket kan kun `"Last: 100×5"`. Teksten er
     derfor `"Last: "` og ikke `"Last session: "`, men to skærme skriver nu samme præfiks foran to
     forskellige populationer. Det er bevidst og står her, ikke i koden alene.
  2. **Tidszone.** `lastPerformedAt` konverteres med `ZoneId.systemDefault()`, samme antagelse som
     resten af appen. En rejse over en datolinje kan flytte en dag.
  3. **`today` er `remember { LocalDate.now() }`.** Står appen åben over midnat i swap-listen,
     opdateres linjen ikke før næste composition. Samme adfærd som programlistens `LocalDate.now()`.
  4. **Ingen visuel bekræftelse** af at rækken vokser pænt med tre linjer i swap-mode. Højden er
     bevist af koden (`heightIn(min = …)`), ikke af et screenshot.
- **Opfølgning:** REVIEW anmodes — swap-mode-rækken bør ses på enheden af revieweren.

## 2026-08-14 - Kandidatfund (IKKE bygget): `variantOf` er død kode

- **Status:** `DEFERRED` — handoffens AC5 punkt 2 forbyder udtrykkeligt at røre det i denne runde.
- **Fund:** `ExerciseLibraryRow`s `variantOf: String? = null` (`ExerciseLibraryScreen.kt:847`) har
  **ingen kaldsteder der sætter den.** Søgning over hele træet giver fem hits, alle inde i
  `ExerciseLibraryRow` selv: deklarationen plus fire aflæsninger (`:854`, `:858`, `:870`, `:971`).
  Rækken har ét kaldsted (`:452`), og det sender den ikke.
- **Konsekvens hvis den fjernes:** `primaryText` bliver altid `meta.exercise.name`, `metaLabel`
  bliver altid udstyr+brand, `nestedTreeLine`-indrykningen forsvinder, og titlens `FontWeight`
  bliver altid `Bold`. Fire grene, alle døde i dag.
- **Hvorfor ikke nu:** runden bliver ikke bredere end de to fund. Parameteren ser ud til at være
  levn fra en tidligere variant-visning, som `FlatVariantGroupRow` + brand-pickeren har erstattet —
  det er en ejerbeslutning om hvorvidt den nestede visning skal genoplives eller begraves, ikke en
  oprydning.
- **Handling:** tages op med ejeren.

## 2026-08-14 - Fravalgt: test af programlistens fem tekster

- **Status:** `SKIPPED`
- **Begrundelse:** `formatRecency` er `private` i `TrainingProgramListScreen.kt` og kan ikke kaldes
  fra testkildesættet. At gøre den `internal` alene for at teste den ville være en ændring af
  programlistens kode i en runde der udtrykkeligt skal lade den ligge (AC5 punkt 4).
  `RecencyBucketTest` pinner de fire buckets `formatRecency` nu bygger på; `"Trained today"`- og
  `"Last trained "`-præfikserne er utestede og efterprøvet ved læsning.
- **Resterende risiko:** en fremtidig ændring af præfikset i programlisten fanges ikke af en test.

---

## [2026-08-14] - Implementering: `exercise-library` (#SWP-01, Del A — begravelsen)

- **Handoff-fil:** `docs/exercise-library/handoffs/exercise-library-handoff-swap-path.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High (PR-12 var uopnåelig kode)
- **Problem:** `ExerciseLibraryScreen`s `isSwapMode` blev udledt af `swapping_planned_id`, en nøgle
  ingen skriver. Hele bibliotekets swap-tilstand — og PR-12's linje med den — var uopnåelig.
- **Søgninger der ligger bag hver sletning** (kørt i dette træ, ikke overtaget fra handoffen):
  1. `grep -rn "swapping_planned_id\|swapping_date" app/src/ docs/` → 3 hits i `app/src/`:
     `TrainingProgramNavHost.kt:143` (`contains`), `:162`, `:163` (`remove`). **Ingen skriver.**
     Efter runden: 0 hits i `app/src/`.
  2. `grep -rn "isSwapMode" app/src/` før: 22 hits, heraf 19 i biblioteket + nav-hosten. Efter:
     kun log-vejen (`QuickExercisePickerSheet`, `WorkoutCalendarScreen:279`) og testene.
  3. `grep -rn "toggleExerciseSelection" app/src/` → de eneste kald med `isSwapMode = true` lå på
     `ExerciseLibraryScreen.kt:472` og `:624`, begge i grene AC2 fjerner. Derfor kunne parameteren
     og `setOf(id)`-grenen fjernes. Efter: fire kald, alle uden parameter.
  4. `grep -rn "ExerciseLibraryScreen(\|ExerciseLibraryRow(" app/src/` → ét kaldsted hver
     (`TrainingProgramNavHost.kt:156`, `ExerciseLibraryScreen.kt:452`). Det er grundlaget for at
     fjerne parametre fra begge signaturer uden at bryde en anden skærm.
  5. `grep -rn "isSelectionMode" app/src/main/` → to indgange til ruten: `BottomNavDestination.kt:68`
     (`false`) og `ProgramBuilderScreen.kt:892` (`true`). AC7-2 efterprøvet: `isBatchAddMode =
     route.isSelectionMode && !isSwapMode` med `isSwapMode` konstant falsk er ordret det samme som
     `route.isSelectionMode`.
- **Tilvalgt løsning:** `isSwapMode` fjernet fra nav-hosten, skærmen og ViewModel'en; hver gren
  kollapset til sin falske side. De to `remove`-kald i `onBack` er væk.
- **Ud over AC2's tabel:** `ExerciseLibraryRow`s `lastPerformanceLabel`-parameter (`:849`) og dens
  `RowMeta`-render (`:975`) er fjernet med. AC4 siger linjen "forlader biblioteket", og parameteren
  er PR-12's egen — en `String?` hvis eneste leverandør slettes, kan aldrig blive andet end null.
  Det er en fortolkning af AC4, ikke en post i AC2's tabel; nævnes her så en QA kan afvise den.
- **Fravalgte alternativer:** *genoplive swap-mode i biblioteket* — se `owner_decisions.md` #E4.
  *Lade `ExerciseLibraryRow.isSingleSelect` (`:846`) gå med* — AC3 siger udtrykkeligt lad den ligge.
  Efterprøvet: `SelectionIndicator(isSingleSelect = true)` kaldes stadig på `:549` og `:583`
  (muskelfilter-arket) og fra `QuickExercisePickerSheet.kt:352`, så parameteren er levende.
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4 (afsendersiden), AC7-2.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryViewmodel.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryViewModelTest.kt`
- **Verifikation:** `./gradlew testDebugUnitTest` og `./gradlew assembleDebug` kørt hver for sig,
  begge grønne. 51 XML-filer, 738 tests, `failures=0 errors=0 skipped=0`.
- **Evidens:** ingen nye screenshots. Runden er en kodesti-rettelse; den tilstand der begraves kunne
  pr. definition ikke fotograferes, hvilket er hele fundet.
- **Resterende risiko:** ingen adfærdsændring er tilsigtet for de to levende indgange (browse og
  batch-add fra program-builderen), men ingen af dem er set på enheden i denne runde.
- **Opfølgning:** REVIEW på batch-add-vejen fra program-builderen, hvis ejeren vil have den
  bekræftet visuelt.

---

## [2026-08-14] - Test slettet: `swap mode always replaces the selection with a single id`

- **Status:** `IMPLEMENTED` (bevidst sletning, én test)
- **Hvorfor:** testen bevogtede `toggleExerciseSelection(id, isSwapMode = true)`s `setOf(id)`-gren.
  Den gren kunne kun nås fra bibliotekets swap-mode, og søgning 1 ovenfor viser at den mode aldrig
  kunne blive sand. Der er ikke noget tilbage at asserte på: parameteren er væk, og et forsøg på at
  bevare testen ville kræve at grenen blev bevaret, hvilket er præcis det ejeren har begravet.
- **Fundet i sig selv:** en grøn test kan bevise at en gren virker, uden at nogen har spurgt om
  grenen kan nås. Det er den samme fejl som PR-12's seks grønne tests på `lastPerformanceLabel`.
  Erstatningen (`QuickExercisePickerSheetTest`) rendrer den rigtige sheet i begge tilstande frem for
  at kalde en funktion.
- **De to nabotests er urørt:** `toggling selection adds and removes ids normally` dækker begge
  tilbageværende grene.
- **En kommentar står på testens plads i filen**, så den næste læser ikke skal grave i historikken.

---

## [2026-08-14] - Fund, ikke bygget (SWP-01)

- **Status:** `DEFERRED` — logget efter handoffens "Runden bliver ikke bredere".
- `ExerciseLibraryScreen.kt:822` — `ExerciseLibraryRow.isSingleSelect` er `false` fra sit ene
  kaldsted, og var det også før denne runde. AC3 siger lad den ligge; det er gjort.
- `ExerciseLibraryScreen.kt:640` (`BrandPickerBottomSheet`) og `:1062` (`FlatVariantGroupRow`) —
  begges `isSingleSelect` er nu `false` fra deres ene kaldsted (`:603`, `:472`). De videresender til
  `SelectionIndicator`, som stadig bruges med `true` andre steder. Samme fravalg som ovenfor.
- `ExerciseLibraryScreen.kt` over `FlatVariantGroupRow` — kommentaren "Pre-existing død kode
  (K5/K6): ingen call-site i filen" er **forkert**: funktionen kaldes på `:466`. En kommentar der
  påstår at levende kode er død, er farligere end den døde kode den skulle beskrive. Ikke rettet —
  det er en anden runde.
- `variantOf` (`:823` m.fl.) — stadig udskudt, jf. AC7-3 og den tidligere post ovenfor.

---

## [2026-08-19] - Implementering: PR-16 — tre felter slettet fra øvelsesmodellen

- **Handoff-fil:** `docs/exercise-library/handoffs/exercise-library-handoff-pr16.md`
- **Ejerbeslutning:** `docs/product-review/2026-08-19-ejersvar.md` — *"Svar: slet alle tre."*
- **Status:** `IMPLEMENTED`
- **Skill:** ingen. Datalag og migration er `docs/arbejdsgang.md` afsnit 4. Fravalgt `ux-review`,
  `ux-qa`, `ui-builder`, `ui-measure`, `run-ironlog`, `training-product-review` — begrundelserne
  står i handoffen.

### Slettet

| Hvad | Fil | Båret af |
| --- | --- | --- |
| `defaultCues: List<String>` | `Exercise.kt:20` + 124 linjer i `ExerciseSeedData.kt` | 2 hits uden for seed-data: entiteten og `Migration_24_25.kt:20` |
| `movementPattern: String?` | `Exercise.kt:22` | 2 hits: entiteten og `Migration_24_25.kt:22` |
| `sledWeightKg: Double` | `Exercise.kt:25` | 6 hits: entiteten, `Migration_24_25.kt:25`, `MIgration 19 20.kt:19,20,49,50` |

Søgningen selv:
`grep -rn "defaultCues|movementPattern|sledWeightKg|default_cues|movement_pattern|sled_weight_kg"
app/src` — nul hits i `ui/`, nul i `data/repository/`, nul i `app/src/test/`, nul i
`app/src/androidTest/`. Bredere, case-insensitiv søgning på `cues`, `sled` og `pattern` tilføjer
kun `planned_exercises.cues`, en anden kolonne som `MIGRATION_34_35` droppede.

### Migrationen

`MIGRATION_39_40` (ny fil), skemaversion 39 → 40, `40.json` eksporteret af Room.

Tabellen genskabes frem for `ALTER TABLE ... DROP COLUMN`, der kræver SQLite 3.35+ (API 31) mod
appens minSdk 28 — samme begrundelse som `MIGRATION_34_35` og `_36_37`.

**Rækkefølgen er rename-først, og det er tællerens skyld.** At kopiere rækker med eksplicitte
id'er hæver selv `sqlite_sequence` til `max(id)`, hvilket kun rækker så langt som den gamle tæller
*er* `max(id)`. Den behøver den ikke være: `BackupRepository` rydder og genindsætter `exercises`,
og kørslen beskrevet i `ZeroIdNormalizer` efterlod tælleren på 158 over en tømt tabel. `DROP TABLE`
først ville slette den række, før nogen kunne læse den, så den gamle tabel omdøbes til side i
stedet.

**Ingen guard, ingen indices at genskabe.** `exercises` har nul indices og nul indgående foreign
keys i `39.json` — `planned_exercises.exerciseId` og `exercise_slots.exerciseId` er indekserede
kolonner, ikke erklærede FK'er. Cascade-faren fra `MIGRATION_34_35` findes derfor ikke her.

### Verifikation af migrationen — uden enheden

CLAUDE.md regel 3b. Telefonen er ikke rørt, og `connectedAndroidTest` er ikke kørt.

`python` findes ikke på maskinen, men `sqlite3` 3.44.4 gør (Android SDK platform-tools). Et
perl-script kører migrationen mod en rigtig SQLite-fil:

- de **fem sætninger parses ud af `Migration_39_40.kt`**, så det er den shippende SQL der kører;
- v39-tabellen oprettes fra `createSql` i `app/schemas/.../39.json`, altså det shippede skema;
- 152 rækker seedes i ejerens form (`movementPattern` NULL og `sledWeightKg` 0 på 152/152,
  `defaultCues` med tekst på 62), med huller i id-serien og `sqlite_sequence` sat 47 over
  `max(id)`;
- alt kører i én transaktion, som Room gør det.

Målt efter kørslen: 152 rækker tilbage, hver tilbageværende kolonne byte-identisk (fingerprint over
alle rækker, sorteret på id), de tre kolonner væk, `sqlite_sequence` stadig 215 mod `max(id)` 168,
ingen `exercises_old` tilbage, tabellen stadig AUTOINCREMENT, og næste insert fik id 216 frem for
at genbruge et brugt. Kolonnelisten er desuden sammenlignet med Rooms egen `40.json` efter build.

**Hvad verifikationen ikke dækker:** Rooms skemavalidering ved åbning. Den sammenligner den
faktiske tabel med `40.json`s `identityHash` og kører kun i Room selv — den er dækket af
`MigrationTest`, som er instrumenteret og **ikke kørt** (regel 3b). Desktop-SQLite 3.44.4 er heller
ikke telefonens bundtede version.

### Backup-kompatibilitet

Efterprøvet, ikke antaget: `BackupRepository.kt:31` sætter `ignoreUnknownKeys = true` på den ene
`Json`, der dekoder `BackupPayload` (`:78`, `:86`), og `Exercise` serialiseres direkte ind i
payloaden. Ældre eksporter, der bærer de tre nøgler, dekoder derfor uændret. Præcedens-kommentar
skrevet ved `BackupPayload.kt`s `exercises`-felt, i samme form som de to der allerede stod der for
v38 og v39, så den næste ikke skal måle det igen.

### Kandidatfund — ikke bygget

- `Converters.fromStringList` / `toStringList` (`Converters.kt`) var kun i brug af `defaultCues` og
  er nu ubrugte. Room fejler ikke på en ubrugt `@TypeConverter`. Ikke slettet: det er en anden
  ændring end den ejeren besluttede.
- **Verifikationsscriptet er ikke lagt i `tools/`.** Det ligger i sessionens scratchpad
  (`verify_39_40.pl`) og forsvinder med den. Metoden — parse `execSQL`-strengene ud af
  migrationsfilen, rejs v39-tabellen fra `schemas/39.json`, kør mod `sqlite3` — er den samme for
  enhver fremtidig migration og er en kandidat til `tools/`. Ikke bygget: `tools/` er fælles
  infrastruktur, og runden bliver ikke bredere.

---

## 2026-09-02 - Implementering: `exercise-library` (#A-1-A11Y)

- **Handoff / Reference:** Impeccable Master Plan — Fase 2 (P2 tilgængelighedshærdning, auditrapport 2026-09-02).
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:**
  1. `ExerciseLibraryRow` brugte en statisk `contentDescription = "More options"` på overflow-ikonknappen (`RowTrailingIconButton`), hvilket ikke gav skærmlæsere kontekst for, hvilken øvelse der blev tilgået.
  2. `IronLogFilterChip` i `EditExerciseScreen` (Target Muscles-sektionen) manglede semantisk differentiering mellem primær, sekundær og ikke-valgt muskelgruppe, så TalkBack-brugere kun fik standard afkrydset/ikke-afkrydset tilstand i stedet for muskelrollens hierarki.
- **Tilvalgt løsning:**
  1. `contentDescription = "More options for ${meta.exercise.name}"` sat på `RowTrailingIconButton` i `ExerciseLibraryRow` (`ExerciseLibraryScreen.kt:881`).
  2. `modifier = Modifier.semantics { stateDescription = when { isPrimary -> "Primary muscle"; isSecondary -> "Secondary muscle"; else -> "Not selected" } }` tilføjet til `IronLogFilterChip` i `EditExerciseScreen.kt` (Target Muscles).
  3. Ny Robolectric semantics-test `ExerciseLibrarySemanticsTest.kt` oprettet til verifikation af både overflow-menuknap og målmuskel-chippenes stateDescription.
- **Fravalgte alternativer:**
  - *Hardcode generisk "More options"*: Utilstrækkeligt jf. WCAG 4.1.2 og Impeccable Audit.
  - *Visuelle ændringer i chippen*: Unødvendige — UI'et bar allerede visuelle badges ("PRIMARY" / "SEC"), så opgaven var 100% semantisk hærdning for assistive teknologi.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibrarySemanticsTest.kt` (ny)
- **Verifikation:**
  - `./gradlew testDebugUnitTest --tests "*ExerciseLibrary*"` grøn (alle tests inkl. `ExerciseLibrarySemanticsTest`, 2/2 passer).
  - `./gradlew testDebugUnitTest --tests "*Exercise*"` grøn.
  - `py tools/detect_antipatterns.py` — 0 overtrædelser (100% clean).
  - `git status -- app/src/test/screenshots/` — 0 goldens rørt.
