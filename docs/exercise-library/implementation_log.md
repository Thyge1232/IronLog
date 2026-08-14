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
